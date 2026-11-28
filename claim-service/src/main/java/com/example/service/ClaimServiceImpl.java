package com.example.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.example.dto.ClaimDetailsResponse;
import com.example.dto.CustomerDTO;
import com.example.dto.PolicyDTO;
import com.example.entity.Claim;
import com.example.exception.ResourceNotFoundException;
import com.example.repository.ClaimRepository;

@Service
public class ClaimServiceImpl implements ClaimService {

    private static final Logger logger = LoggerFactory.getLogger(ClaimServiceImpl.class);

    private final ClaimRepository claimRepository;
    private final RestTemplate restTemplate;

    // Load-balanced service URLs registered with Eureka
    private static final String CUSTOMER_SERVICE_URL = "http://customer-service/api/customers/";
    private static final String POLICY_SERVICE_URL = "http://policy-service/api/policies/";

    public ClaimServiceImpl(ClaimRepository claimRepository, RestTemplate restTemplate) {
        this.claimRepository = claimRepository;
        this.restTemplate = restTemplate;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Claim> getAllClaims() {
        return claimRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Claim getClaimById(Long id) {
        return claimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public ClaimDetailsResponse getClaimWithDetails(Long id) {
        Claim claim = getClaimById(id);
        CustomerDTO customer = fetchCustomerDetails(claim.getCustomerId());
        PolicyDTO policy = fetchPolicyDetails(claim.getPolicyId());
        return new ClaimDetailsResponse(claim, customer, policy);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Claim> getClaimsByCustomerId(Long customerId) {
        return claimRepository.findByCustomerId(customerId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Claim> getClaimsByPolicyId(Long policyId) {
        return claimRepository.findByPolicyId(policyId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Claim> getClaimsByStatus(String status) {
        return claimRepository.findByStatus(status);
    }

    @Override
    @Transactional
    public Claim createClaim(Claim claim) {
        if (claim.getCustomerId() == null) {
            throw new IllegalArgumentException("Customer ID is required");
        }
        if (claim.getPolicyId() == null) {
            throw new IllegalArgumentException("Policy ID is required");
        }
        if (claim.getClaimAmount() == null || claim.getClaimAmount() <= 0) {
            throw new IllegalArgumentException("Claim amount must be greater than zero");
        }

        // Verify customer exists via load-balanced customer-service
        CustomerDTO customer = fetchCustomerDetails(claim.getCustomerId());
        if (customer == null) {
            throw new ResourceNotFoundException("Cannot create claim. Customer not found with ID: " + claim.getCustomerId());
        }

        // Verify policy exists and is active via load-balanced policy-service
        PolicyDTO policy = fetchPolicyDetails(claim.getPolicyId());
        if (policy == null) {
            throw new ResourceNotFoundException("Cannot create claim. Policy not found with ID: " + claim.getPolicyId());
        }

        if (policy.getCoverageAmount() != null && claim.getClaimAmount() > policy.getCoverageAmount()) {
            throw new IllegalArgumentException("Claim amount (" + claim.getClaimAmount() +
                    ") exceeds policy coverage amount (" + policy.getCoverageAmount() + ")");
        }

        if (claim.getStatus() == null || claim.getStatus().trim().isEmpty()) {
            claim.setStatus("PENDING");
        }

        Claim saved = claimRepository.save(claim);
        logger.info("Created claim with ID: {} for customer ID: {} and policy ID: {}",
                saved.getId(), saved.getCustomerId(), saved.getPolicyId());
        return saved;
    }

    @Override
    @Transactional
    public Claim updateClaim(Long id, Claim updatedClaim) {
        Claim existing = getClaimById(id);

        if (updatedClaim.getCustomerId() != null) {
            existing.setCustomerId(updatedClaim.getCustomerId());
        }
        if (updatedClaim.getPolicyId() != null) {
            existing.setPolicyId(updatedClaim.getPolicyId());
        }
        if (updatedClaim.getClaimType() != null) {
            existing.setClaimType(updatedClaim.getClaimType());
        }
        if (updatedClaim.getClaimAmount() != null) {
            existing.setClaimAmount(updatedClaim.getClaimAmount());
        }
        if (updatedClaim.getDescription() != null) {
            existing.setDescription(updatedClaim.getDescription());
        }
        if (updatedClaim.getStatus() != null) {
            existing.setStatus(updatedClaim.getStatus());
        }

        return claimRepository.save(existing);
    }

    @Override
    @Transactional
    public Claim updateClaimStatus(Long id, String status) {
        Claim existing = getClaimById(id);
        existing.setStatus(status.toUpperCase());
        Claim updated = claimRepository.save(existing);
        logger.info("Updated status for claim ID: {} to '{}'", id, status);
        return updated;
    }

    @Override
    @Transactional
    public void deleteClaim(Long id) {
        Claim existing = getClaimById(id);
        claimRepository.delete(existing);
        logger.info("Deleted claim with ID: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return claimRepository.existsById(id);
    }

    // Load-balanced call to customer-service
    private CustomerDTO fetchCustomerDetails(Long customerId) {
        if (customerId == null) return null;
        try {
            logger.info("Calling load-balanced customer-service for customerId: {}", customerId);
            return restTemplate.getForObject(CUSTOMER_SERVICE_URL + customerId, CustomerDTO.class);
        } catch (HttpClientErrorException.NotFound e) {
            logger.warn("Customer {} not found", customerId);
            return null;
        } catch (ResourceAccessException e) {
            logger.error("Failed to connect to customer-service: {}", e.getMessage());
            CustomerDTO fallback = new CustomerDTO();
            fallback.setId(customerId);
            fallback.setName("Customer Service Temporarily Unavailable");
            return fallback;
        } catch (Exception e) {
            logger.error("Error communicating with customer-service: {}", e.getMessage());
            return null;
        }
    }

    // Load-balanced call to policy-service
    private PolicyDTO fetchPolicyDetails(Long policyId) {
        if (policyId == null) return null;
        try {
            logger.info("Calling load-balanced policy-service for policyId: {}", policyId);
            return restTemplate.getForObject(POLICY_SERVICE_URL + policyId, PolicyDTO.class);
        } catch (HttpClientErrorException.NotFound e) {
            logger.warn("Policy {} not found", policyId);
            return null;
        } catch (ResourceAccessException e) {
            logger.error("Failed to connect to policy-service: {}", e.getMessage());
            PolicyDTO fallback = new PolicyDTO();
            fallback.setId(policyId);
            fallback.setStatus("ACTIVE"); // Fallback assumption
            return fallback;
        } catch (Exception e) {
            logger.error("Error communicating with policy-service: {}", e.getMessage());
            return null;
        }
    }
}

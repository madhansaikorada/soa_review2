package com.klu.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.klu.dto.CustomerDTO;
import com.klu.dto.PolicyResponse;
import com.klu.entity.Policy;
import com.klu.exception.ResourceNotFoundException;
import com.klu.repository.PolicyRepository;

@Service
public class PolicyServiceImpl implements PolicyService {

    private static final Logger logger = LoggerFactory.getLogger(PolicyServiceImpl.class);

    private final PolicyRepository policyRepository;
    private final RestTemplate restTemplate;

    // Load-balanced service URL resolved via Eureka
    private static final String CUSTOMER_SERVICE_URL = "http://customer-service/api/customers/";

    public PolicyServiceImpl(PolicyRepository policyRepository, RestTemplate restTemplate) {
        this.policyRepository = policyRepository;
        this.restTemplate = restTemplate;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Policy> getAllPolicies() {
        return policyRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Policy getPolicyById(Long id) {
        return policyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Policy not found with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public PolicyResponse getPolicyWithCustomerDetails(Long id) {
        Policy policy = getPolicyById(id);
        CustomerDTO customer = fetchCustomerDetails(policy.getCustomerId());
        return new PolicyResponse(policy, customer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Policy> getPoliciesByCustomerId(Long customerId) {
        return policyRepository.findByCustomerId(customerId);
    }

    @Override
    @Transactional
    public Policy createPolicy(Policy policy) {
        if (policy.getCustomerId() == null) {
            throw new IllegalArgumentException("Customer ID is required to create a policy");
        }

        // Verify Customer exists in customer-service via Load-Balanced RestTemplate
        CustomerDTO customer = fetchCustomerDetails(policy.getCustomerId());
        if (customer == null) {
            logger.warn("Customer validation failed for ID: {}", policy.getCustomerId());
            throw new ResourceNotFoundException("Cannot create policy. Customer with ID " + policy.getCustomerId() + " not found in Customer Service.");
        }

        if (policy.getStatus() == null || policy.getStatus().trim().isEmpty()) {
            policy.setStatus("ACTIVE");
        }

        Policy saved = policyRepository.save(policy);
        logger.info("Created policy '{}' for customer ID: {}", saved.getPolicyNumber(), saved.getCustomerId());
        return saved;
    }

    @Override
    @Transactional
    public Policy updatePolicy(Long id, Policy updatedPolicy) {
        Policy existingPolicy = getPolicyById(id);

        if (updatedPolicy.getCustomerId() != null) {
            existingPolicy.setCustomerId(updatedPolicy.getCustomerId());
        }
        if (updatedPolicy.getPolicyNumber() != null) {
            existingPolicy.setPolicyNumber(updatedPolicy.getPolicyNumber());
        }
        if (updatedPolicy.getPolicyType() != null) {
            existingPolicy.setPolicyType(updatedPolicy.getPolicyType());
        }
        if (updatedPolicy.getPremiumAmount() != null) {
            existingPolicy.setPremiumAmount(updatedPolicy.getPremiumAmount());
        }
        if (updatedPolicy.getCoverageAmount() != null) {
            existingPolicy.setCoverageAmount(updatedPolicy.getCoverageAmount());
        }
        if (updatedPolicy.getStartDate() != null) {
            existingPolicy.setStartDate(updatedPolicy.getStartDate());
        }
        if (updatedPolicy.getEndDate() != null) {
            existingPolicy.setEndDate(updatedPolicy.getEndDate());
        }
        if (updatedPolicy.getStatus() != null) {
            existingPolicy.setStatus(updatedPolicy.getStatus());
        }

        return policyRepository.save(existingPolicy);
    }

    @Override
    @Transactional
    public void deletePolicy(Long id) {
        Policy existing = getPolicyById(id);
        policyRepository.delete(existing);
        logger.info("Deleted policy with ID: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return policyRepository.existsById(id);
    }

    // Helper method using @LoadBalanced RestTemplate
    private CustomerDTO fetchCustomerDetails(Long customerId) {
        if (customerId == null) return null;
        try {
            logger.info("Calling load-balanced customer-service for customerId: {}", customerId);
            return restTemplate.getForObject(CUSTOMER_SERVICE_URL + customerId, CustomerDTO.class);
        } catch (HttpClientErrorException.NotFound e) {
            logger.warn("Customer {} not found in customer-service", customerId);
            return null;
        } catch (ResourceAccessException e) {
            logger.error("Failed to connect to customer-service via Eureka: {}", e.getMessage());
            // Return null or placeholder if customer-service is temporarily unreachable
            CustomerDTO fallback = new CustomerDTO();
            fallback.setId(customerId);
            fallback.setName("Service Temporarily Unavailable");
            return fallback;
        } catch (Exception e) {
            logger.error("Error communicating with customer-service: {}", e.getMessage());
            return null;
        }
    }
}

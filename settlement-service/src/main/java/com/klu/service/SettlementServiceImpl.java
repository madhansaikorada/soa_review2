package com.klu.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.klu.dto.ClaimDTO;
import com.klu.dto.CustomerDTO;
import com.klu.dto.SettlementDetailsResponse;
import com.klu.entity.Settlement;
import com.klu.exception.ResourceNotFoundException;
import com.klu.repository.SettlementRepository;

@Service
public class SettlementServiceImpl implements SettlementService {

    private static final Logger logger = LoggerFactory.getLogger(SettlementServiceImpl.class);

    private final SettlementRepository settlementRepository;
    private final RestTemplate restTemplate;

    // Load-balanced URLs discovered via Eureka
    private static final String CLAIM_SERVICE_URL = "http://claim-service/api/claims/";
    private static final String CUSTOMER_SERVICE_URL = "http://customer-service/api/customers/";

    public SettlementServiceImpl(SettlementRepository settlementRepository, RestTemplate restTemplate) {
        this.settlementRepository = settlementRepository;
        this.restTemplate = restTemplate;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Settlement> getAllSettlements() {
        return settlementRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Settlement getSettlementById(Long id) {
        return settlementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Settlement not found with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public SettlementDetailsResponse getSettlementWithDetails(Long id) {
        Settlement settlement = getSettlementById(id);
        ClaimDTO claim = fetchClaimDetails(settlement.getClaimId());
        CustomerDTO customer = fetchCustomerDetails(settlement.getCustomerId());
        return new SettlementDetailsResponse(settlement, claim, customer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Settlement> getSettlementsByCustomerId(Long customerId) {
        return settlementRepository.findByCustomerId(customerId);
    }

    @Override
    @Transactional(readOnly = true)
    public Settlement getSettlementByClaimId(Long claimId) {
        return settlementRepository.findByClaimId(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("No settlement found for claim ID: " + claimId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Settlement> getSettlementsByStatus(String status) {
        return settlementRepository.findByStatus(status);
    }

    @Override
    @Transactional
    public Settlement createSettlement(Settlement settlement) {
        if (settlement.getClaimId() == null) {
            throw new IllegalArgumentException("Claim ID is required for settlement");
        }
        if (settlement.getCustomerId() == null) {
            throw new IllegalArgumentException("Customer ID is required for settlement");
        }
        if (settlement.getSettlementAmount() == null || settlement.getSettlementAmount() <= 0) {
            throw new IllegalArgumentException("Settlement amount must be greater than zero");
        }

        // Verify claim exists via load-balanced claim-service
        ClaimDTO claim = fetchClaimDetails(settlement.getClaimId());
        if (claim == null) {
            throw new ResourceNotFoundException("Cannot process settlement: Claim not found with ID: " + settlement.getClaimId());
        }

        // Verify customer exists via load-balanced customer-service
        CustomerDTO customer = fetchCustomerDetails(settlement.getCustomerId());
        if (customer == null) {
            throw new ResourceNotFoundException("Cannot process settlement: Customer not found with ID: " + settlement.getCustomerId());
        }

        // Validate settlement amount against approved claim amount
        if (claim.getClaimAmount() != null && settlement.getSettlementAmount() > claim.getClaimAmount()) {
            throw new IllegalArgumentException("Settlement amount (" + settlement.getSettlementAmount() +
                    ") cannot exceed approved claim amount (" + claim.getClaimAmount() + ")");
        }

        if (settlement.getStatus() == null || settlement.getStatus().trim().isEmpty()) {
            settlement.setStatus("COMPLETED");
        }

        Settlement saved = settlementRepository.save(settlement);
        logger.info("Created settlement with ID: {} for claim ID: {}", saved.getId(), saved.getClaimId());

        // Automatically update the claim's status in claim-service to SETTLED via load-balanced RestTemplate
        notifyClaimSettled(settlement.getClaimId());

        return saved;
    }

    @Override
    @Transactional
    public Settlement updateSettlement(Long id, Settlement updatedSettlement) {
        Settlement existing = getSettlementById(id);

        if (updatedSettlement.getClaimId() != null) {
            existing.setClaimId(updatedSettlement.getClaimId());
        }
        if (updatedSettlement.getCustomerId() != null) {
            existing.setCustomerId(updatedSettlement.getCustomerId());
        }
        if (updatedSettlement.getSettlementAmount() != null) {
            existing.setSettlementAmount(updatedSettlement.getSettlementAmount());
        }
        if (updatedSettlement.getSettlementDate() != null) {
            existing.setSettlementDate(updatedSettlement.getSettlementDate());
        }
        if (updatedSettlement.getPaymentMethod() != null) {
            existing.setPaymentMethod(updatedSettlement.getPaymentMethod());
        }
        if (updatedSettlement.getStatus() != null) {
            existing.setStatus(updatedSettlement.getStatus());
        }
        if (updatedSettlement.getTransactionReference() != null) {
            existing.setTransactionReference(updatedSettlement.getTransactionReference());
        }

        return settlementRepository.save(existing);
    }

    @Override
    @Transactional
    public void deleteSettlement(Long id) {
        Settlement existing = getSettlementById(id);
        settlementRepository.delete(existing);
        logger.info("Deleted settlement with ID: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return settlementRepository.existsById(id);
    }

    // Load-balanced call to claim-service
    private ClaimDTO fetchClaimDetails(Long claimId) {
        if (claimId == null) return null;
        try {
            logger.info("Calling load-balanced claim-service for claimId: {}", claimId);
            return restTemplate.getForObject(CLAIM_SERVICE_URL + claimId, ClaimDTO.class);
        } catch (HttpClientErrorException.NotFound e) {
            logger.warn("Claim {} not found in claim-service", claimId);
            return null;
        } catch (ResourceAccessException e) {
            logger.error("Failed to connect to claim-service: {}", e.getMessage());
            ClaimDTO fallback = new ClaimDTO();
            fallback.setId(claimId);
            fallback.setStatus("APPROVED"); // Fallback
            return fallback;
        } catch (Exception e) {
            logger.error("Error communicating with claim-service: {}", e.getMessage());
            return null;
        }
    }

    // Load-balanced call to customer-service
    private CustomerDTO fetchCustomerDetails(Long customerId) {
        if (customerId == null) return null;
        try {
            logger.info("Calling load-balanced customer-service for customerId: {}", customerId);
            return restTemplate.getForObject(CUSTOMER_SERVICE_URL + customerId, CustomerDTO.class);
        } catch (HttpClientErrorException.NotFound e) {
            logger.warn("Customer {} not found in customer-service", customerId);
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

    // Update claim status to SETTLED via load-balanced RestTemplate
    private void notifyClaimSettled(Long claimId) {
        try {
            String url = CLAIM_SERVICE_URL + claimId + "/status?status=SETTLED";
            restTemplate.put(url, null);
            logger.info("Notified claim-service: Claim ID {} status updated to SETTLED", claimId);
        } catch (Exception e) {
            logger.warn("Could not notify claim-service about settlement for claim ID {}: {}", claimId, e.getMessage());
        }
    }
}

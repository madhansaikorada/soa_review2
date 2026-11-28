package com.klu.service;

import java.util.List;

import com.klu.dto.SettlementDetailsResponse;
import com.klu.entity.Settlement;

public interface SettlementService {

    List<Settlement> getAllSettlements();

    Settlement getSettlementById(Long id);

    SettlementDetailsResponse getSettlementWithDetails(Long id);

    List<Settlement> getSettlementsByCustomerId(Long customerId);

    Settlement getSettlementByClaimId(Long claimId);

    List<Settlement> getSettlementsByStatus(String status);

    Settlement createSettlement(Settlement settlement);

    Settlement updateSettlement(Long id, Settlement settlement);

    void deleteSettlement(Long id);

    boolean existsById(Long id);
}

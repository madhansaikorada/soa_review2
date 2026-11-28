package com.example.service;

import java.util.List;

import com.example.dto.ClaimDetailsResponse;
import com.example.entity.Claim;

public interface ClaimService {

    List<Claim> getAllClaims();

    Claim getClaimById(Long id);

    ClaimDetailsResponse getClaimWithDetails(Long id);

    List<Claim> getClaimsByCustomerId(Long customerId);

    List<Claim> getClaimsByPolicyId(Long policyId);

    List<Claim> getClaimsByStatus(String status);

    Claim createClaim(Claim claim);

    Claim updateClaim(Long id, Claim claim);

    Claim updateClaimStatus(Long id, String status);

    void deleteClaim(Long id);

    boolean existsById(Long id);
}

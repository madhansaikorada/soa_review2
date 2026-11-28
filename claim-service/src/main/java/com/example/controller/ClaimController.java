package com.example.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.dto.ClaimDetailsResponse;
import com.example.entity.Claim;
import com.example.service.ClaimService;

@RestController
@RequestMapping("/api/claims")
@CrossOrigin(origins = "*")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    // GET all claims
    @GetMapping
    public ResponseEntity<List<Claim>> getAllClaims() {
        return ResponseEntity.ok(claimService.getAllClaims());
    }

    // GET claim by ID
    @GetMapping("/{id}")
    public ResponseEntity<Claim> getClaimById(@PathVariable Long id) {
        return ResponseEntity.ok(claimService.getClaimById(id));
    }

    // GET claim with Customer and Policy details (Inter-service Load Balancing)
    @GetMapping("/{id}/details")
    public ResponseEntity<ClaimDetailsResponse> getClaimWithDetails(@PathVariable Long id) {
        return ResponseEntity.ok(claimService.getClaimWithDetails(id));
    }

    // GET claims by Customer ID
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<Claim>> getClaimsByCustomerId(@PathVariable Long customerId) {
        return ResponseEntity.ok(claimService.getClaimsByCustomerId(customerId));
    }

    // GET claims by Policy ID
    @GetMapping("/policy/{policyId}")
    public ResponseEntity<List<Claim>> getClaimsByPolicyId(@PathVariable Long policyId) {
        return ResponseEntity.ok(claimService.getClaimsByPolicyId(policyId));
    }

    // GET claims by Status
    @GetMapping("/status/{status}")
    public ResponseEntity<List<Claim>> getClaimsByStatus(@PathVariable String status) {
        return ResponseEntity.ok(claimService.getClaimsByStatus(status));
    }

    // POST create claim (Validates customer and policy via load-balanced RestTemplate)
    @PostMapping
    public ResponseEntity<Claim> createClaim(@RequestBody Claim claim) {
        Claim created = claimService.createClaim(claim);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // PUT update claim
    @PutMapping("/{id}")
    public ResponseEntity<Claim> updateClaim(
            @PathVariable Long id,
            @RequestBody Claim updatedClaim) {
        Claim updated = claimService.updateClaim(id, updatedClaim);
        return ResponseEntity.ok(updated);
    }

    // PUT update claim status (e.g. APPROVED, REJECTED, SETTLED)
    @PutMapping("/{id}/status")
    public ResponseEntity<Claim> updateClaimStatus(
            @PathVariable Long id,
            @RequestParam String status) {
        Claim updated = claimService.updateClaimStatus(id, status);
        return ResponseEntity.ok(updated);
    }

    // DELETE claim
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteClaim(@PathVariable Long id) {
        claimService.deleteClaim(id);
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Claim with ID " + id + " deleted successfully");
        return ResponseEntity.ok(response);
    }
}

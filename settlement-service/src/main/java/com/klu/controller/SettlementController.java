package com.klu.controller;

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
import org.springframework.web.bind.annotation.RestController;

import com.klu.dto.SettlementDetailsResponse;
import com.klu.entity.Settlement;
import com.klu.service.SettlementService;

@RestController
@RequestMapping("/api/settlements")
@CrossOrigin(origins = "*")
public class SettlementController {

    private final SettlementService settlementService;

    public SettlementController(SettlementService settlementService) {
        this.settlementService = settlementService;
    }

    // GET all settlements
    @GetMapping
    public ResponseEntity<List<Settlement>> getAllSettlements() {
        return ResponseEntity.ok(settlementService.getAllSettlements());
    }

    // GET settlement by ID
    @GetMapping("/{id}")
    public ResponseEntity<Settlement> getSettlementById(@PathVariable Long id) {
        return ResponseEntity.ok(settlementService.getSettlementById(id));
    }

    // GET settlement with Claim & Customer details (Inter-service Load Balancing)
    @GetMapping("/{id}/details")
    public ResponseEntity<SettlementDetailsResponse> getSettlementWithDetails(@PathVariable Long id) {
        return ResponseEntity.ok(settlementService.getSettlementWithDetails(id));
    }

    // GET settlements by Customer ID
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<Settlement>> getSettlementsByCustomerId(@PathVariable Long customerId) {
        return ResponseEntity.ok(settlementService.getSettlementsByCustomerId(customerId));
    }

    // GET settlement by Claim ID
    @GetMapping("/claim/{claimId}")
    public ResponseEntity<Settlement> getSettlementByClaimId(@PathVariable Long claimId) {
        return ResponseEntity.ok(settlementService.getSettlementByClaimId(claimId));
    }

    // GET settlements by Status
    @GetMapping("/status/{status}")
    public ResponseEntity<List<Settlement>> getSettlementsByStatus(@PathVariable String status) {
        return ResponseEntity.ok(settlementService.getSettlementsByStatus(status));
    }

    // POST create settlement (Validates claim and customer via load balancing, auto-updates claim status)
    @PostMapping
    public ResponseEntity<Settlement> createSettlement(@RequestBody Settlement settlement) {
        Settlement created = settlementService.createSettlement(settlement);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // PUT update settlement
    @PutMapping("/{id}")
    public ResponseEntity<Settlement> updateSettlement(
            @PathVariable Long id,
            @RequestBody Settlement updatedSettlement) {
        Settlement updated = settlementService.updateSettlement(id, updatedSettlement);
        return ResponseEntity.ok(updated);
    }

    // DELETE settlement
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteSettlement(@PathVariable Long id) {
        settlementService.deleteSettlement(id);
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Settlement with ID " + id + " deleted successfully");
        return ResponseEntity.ok(response);
    }
}

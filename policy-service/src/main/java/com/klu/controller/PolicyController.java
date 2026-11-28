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

import com.klu.dto.PolicyResponse;
import com.klu.entity.Policy;
import com.klu.service.PolicyService;

@RestController
@RequestMapping("/api/policies")
@CrossOrigin(origins = "*")
public class PolicyController {

    private final PolicyService policyService;

    public PolicyController(PolicyService policyService) {
        this.policyService = policyService;
    }

    // GET all policies
    @GetMapping
    public ResponseEntity<List<Policy>> getAllPolicies() {
        return ResponseEntity.ok(policyService.getAllPolicies());
    }

    // GET policy by ID
    @GetMapping("/{id}")
    public ResponseEntity<Policy> getPolicyById(@PathVariable Long id) {
        return ResponseEntity.ok(policyService.getPolicyById(id));
    }

    // GET policy with Customer Details (Inter-service Load Balancing)
    @GetMapping("/{id}/details")
    public ResponseEntity<PolicyResponse> getPolicyWithCustomerDetails(@PathVariable Long id) {
        return ResponseEntity.ok(policyService.getPolicyWithCustomerDetails(id));
    }

    // GET policies by Customer ID
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<Policy>> getPoliciesByCustomerId(@PathVariable Long customerId) {
        return ResponseEntity.ok(policyService.getPoliciesByCustomerId(customerId));
    }

    // POST create policy (Verifies customer via load-balanced customer-service)
    @PostMapping
    public ResponseEntity<Policy> createPolicy(@RequestBody Policy policy) {
        Policy created = policyService.createPolicy(policy);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // PUT update policy
    @PutMapping("/{id}")
    public ResponseEntity<Policy> updatePolicy(
            @PathVariable Long id,
            @RequestBody Policy updatedPolicy) {
        Policy updated = policyService.updatePolicy(id, updatedPolicy);
        return ResponseEntity.ok(updated);
    }

    // DELETE policy
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deletePolicy(@PathVariable Long id) {
        policyService.deletePolicy(id);
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Policy with ID " + id + " deleted successfully");
        return ResponseEntity.ok(response);
    }
}

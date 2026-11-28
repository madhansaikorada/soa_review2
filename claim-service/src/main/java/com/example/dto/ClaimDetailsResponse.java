package com.example.dto;

import com.example.entity.Claim;

public class ClaimDetailsResponse {

    private Claim claim;
    private CustomerDTO customer;
    private PolicyDTO policy;

    public ClaimDetailsResponse() {
    }

    public ClaimDetailsResponse(Claim claim, CustomerDTO customer, PolicyDTO policy) {
        this.claim = claim;
        this.customer = customer;
        this.policy = policy;
    }

    public Claim getClaim() {
        return claim;
    }

    public void setClaim(Claim claim) {
        this.claim = claim;
    }

    public CustomerDTO getCustomer() {
        return customer;
    }

    public void setCustomer(CustomerDTO customer) {
        this.customer = customer;
    }

    public PolicyDTO getPolicy() {
        return policy;
    }

    public void setPolicy(PolicyDTO policy) {
        this.policy = policy;
    }
}

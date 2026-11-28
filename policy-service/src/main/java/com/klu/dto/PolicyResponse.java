package com.klu.dto;

import com.klu.entity.Policy;

public class PolicyResponse {

    private Policy policy;
    private CustomerDTO customer;

    public PolicyResponse() {
    }

    public PolicyResponse(Policy policy, CustomerDTO customer) {
        this.policy = policy;
        this.customer = customer;
    }

    public Policy getPolicy() {
        return policy;
    }

    public void setPolicy(Policy policy) {
        this.policy = policy;
    }

    public CustomerDTO getCustomer() {
        return customer;
    }

    public void setCustomer(CustomerDTO customer) {
        this.customer = customer;
    }
}

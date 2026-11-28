package com.klu.service;

import java.util.List;

import com.klu.dto.PolicyResponse;
import com.klu.entity.Policy;

public interface PolicyService {

    List<Policy> getAllPolicies();

    Policy getPolicyById(Long id);

    PolicyResponse getPolicyWithCustomerDetails(Long id);

    List<Policy> getPoliciesByCustomerId(Long customerId);

    Policy createPolicy(Policy policy);

    Policy updatePolicy(Long id, Policy policy);

    void deletePolicy(Long id);

    boolean existsById(Long id);
}

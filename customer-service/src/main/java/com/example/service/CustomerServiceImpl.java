package com.example.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.entity.Customer;
import com.example.exception.ResourceNotFoundException;
import com.example.repository.CustomerRepository;

@Service
public class CustomerServiceImpl implements CustomerService {

    private static final Logger logger = LoggerFactory.getLogger(CustomerServiceImpl.class);

    private final CustomerRepository customerRepository;

    public CustomerServiceImpl(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Customer getCustomerById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Customer getCustomerByEmail(String email) {
        return customerRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with email: " + email));
    }

    @Override
    @Transactional
    public Customer addCustomer(Customer customer) {
        if (customer.getName() == null || customer.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Customer name is required");
        }
        if (customer.getEmail() == null || customer.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("Customer email is required");
        }
        if (customerRepository.existsByEmail(customer.getEmail())) {
            throw new IllegalArgumentException("Customer already exists with email: " + customer.getEmail());
        }

        Customer saved = customerRepository.save(customer);
        logger.info("Successfully added new customer with ID: {}", saved.getId());
        return saved;
    }

    @Override
    @Transactional
    public Customer updateCustomer(Long id, Customer customer) {
        Customer existing = getCustomerById(id);

        if (customer.getName() != null && !customer.getName().trim().isEmpty()) {
            existing.setName(customer.getName());
        }
        if (customer.getEmail() != null && !customer.getEmail().trim().isEmpty()) {
            // Check email uniqueness if modified
            if (!existing.getEmail().equalsIgnoreCase(customer.getEmail()) &&
                customerRepository.existsByEmail(customer.getEmail())) {
                throw new IllegalArgumentException("Email already in use by another customer: " + customer.getEmail());
            }
            existing.setEmail(customer.getEmail());
        }
        if (customer.getPhone() != null) {
            existing.setPhone(customer.getPhone());
        }
        if (customer.getAddress() != null) {
            existing.setAddress(customer.getAddress());
        }

        Customer updated = customerRepository.save(existing);
        logger.info("Updated customer with ID: {}", updated.getId());
        return updated;
    }

    @Override
    @Transactional
    public void deleteCustomer(Long id) {
        Customer existing = getCustomerById(id);
        customerRepository.delete(existing);
        logger.info("Deleted customer with ID: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return customerRepository.existsById(id);
    }
}

package com.fincore.service;

import com.fincore.exception.FincoreException;
import com.fincore.exception.ResourceNotFoundException;
import com.fincore.model.Customer;
import com.fincore.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * CustomerService
 * Demonstrates:
 *  - Service-layer encapsulation
 *  - Caching (Week 3 scalability)
 *  - Exception propagation
 *  - Logging strategy
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class CustomerService {

    private final CustomerRepository customerRepository;

    @Transactional(readOnly = true)
    @Cacheable("customers")
    public List<Customer> getAllCustomers() {
        log.info("Fetching all customers");
        return customerRepository.findAll();
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "customer", key = "#id")
    public Customer getCustomerById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", id));
    }

    @CacheEvict(value = {"customers", "customer"}, allEntries = true)
    public Customer createCustomer(Customer customer) {
        if (customerRepository.existsByEmail(customer.getEmail())) {
            throw new FincoreException(
                "Email already registered: " + customer.getEmail(), "DUPLICATE_EMAIL");
        }
        Customer saved = customerRepository.save(customer);
        log.info("Created customer id={} email={}", saved.getId(), saved.getEmail());
        return saved;
    }

    @CacheEvict(value = {"customers", "customer"}, allEntries = true)
    public Customer updateCustomer(Long id, Customer updates) {
        Customer existing = getCustomerById(id);
        existing.setFirstName(updates.getFirstName());
        existing.setLastName(updates.getLastName());
        existing.setPhoneNumber(updates.getPhoneNumber());
        existing.setCountry(updates.getCountry());
        return customerRepository.save(existing);
    }

    @CacheEvict(value = {"customers", "customer"}, allEntries = true)
    public void deleteCustomer(Long id) {
        Customer c = getCustomerById(id);
        customerRepository.delete(c);
        log.info("Deleted customer id={}", id);
    }
}

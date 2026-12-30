package com.vehicle.service.service;

import com.vehicle.service.api.dto.Requests.CustomerRequest;
import com.vehicle.service.domain.Customer;
import com.vehicle.service.exception.BusinessRuleException;
import com.vehicle.service.exception.DuplicateResourceException;
import com.vehicle.service.exception.ResourceNotFoundException;
import com.vehicle.service.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class CustomerService {
    private final CustomerRepository customers;

    public CustomerService(CustomerRepository customers) { this.customers = customers; }

    @Transactional(readOnly = true)
    public List<Customer> findAll() { return customers.findAll(); }

    @Transactional(readOnly = true)
    public Customer findById(Long id) {
        return customers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + id));
    }

    public Customer create(CustomerRequest request) {
        String phone = normalizePhone(request.phone());
        String email = normalizeEmail(request.email());
        if (customers.existsByPhone(phone)) {
            throw new DuplicateResourceException("A customer with this phone number already exists");
        }
        if (email != null && customers.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("A customer with this email address already exists");
        }
        Customer customer = new Customer();
        apply(customer, request, phone, email);
        return customers.save(customer);
    }

    public Customer update(Long id, CustomerRequest request) {
        Customer customer = findById(id);
        String phone = normalizePhone(request.phone());
        String email = normalizeEmail(request.email());
        if (customers.existsByPhoneAndCustomerIdNot(phone, id)) {
            throw new DuplicateResourceException("A customer with this phone number already exists");
        }
        if (email != null && customers.existsByEmailIgnoreCaseAndCustomerIdNot(email, id)) {
            throw new DuplicateResourceException("A customer with this email address already exists");
        }
        apply(customer, request, phone, email);
        return customers.save(customer);
    }

    public void delete(Long id) {
        Customer customer = findById(id);
        if (!customer.getVehicles().isEmpty()) {
            throw new BusinessRuleException("Customer cannot be deleted because vehicles are registered");
        }
        customers.delete(customer);
    }

    private void apply(Customer customer, CustomerRequest request, String phone, String email) {
        customer.setFullName(request.fullName().trim());
        customer.setPhone(phone);
        customer.setEmail(email);
        customer.setAddress(request.address() == null || request.address().isBlank() ? null : request.address().trim());
    }

    private String normalizePhone(String phone) {
        return phone.trim().replaceAll("[\\s\\-()]", "");
    }

    private String normalizeEmail(String email) {
        return email == null || email.isBlank() ? null : email.trim().toLowerCase();
    }
}

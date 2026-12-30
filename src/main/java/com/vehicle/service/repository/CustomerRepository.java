package com.vehicle.service.repository;

import com.vehicle.service.domain.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    boolean existsByPhone(String phone);
    boolean existsByPhoneAndCustomerIdNot(String phone, Long customerId);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndCustomerIdNot(String email, Long customerId);
}

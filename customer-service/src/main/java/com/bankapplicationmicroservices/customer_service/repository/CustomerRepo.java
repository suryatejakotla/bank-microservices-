package com.bankapplicationmicroservices.customer_service.repository;

import com.bankapplicationmicroservices.customer_service.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerRepo extends JpaRepository<Customer, Long> {

}

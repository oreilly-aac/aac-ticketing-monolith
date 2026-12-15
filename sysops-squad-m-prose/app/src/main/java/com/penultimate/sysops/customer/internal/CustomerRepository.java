package com.penultimate.sysops.customer.internal;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface CustomerRepository extends JpaRepository<CustomerEntity, String> {

    List<CustomerEntity> findAllByOrderByCreatedAtDesc();
}

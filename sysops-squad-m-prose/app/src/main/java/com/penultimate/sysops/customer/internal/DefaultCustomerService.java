package com.penultimate.sysops.customer.internal;

import com.penultimate.sysops.customer.Customer;
import com.penultimate.sysops.customer.CustomerRequest;
import com.penultimate.sysops.customer.CustomerService;
import com.penultimate.sysops.shared.NotFoundException;
import com.penultimate.sysops.shared.ShortId;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class DefaultCustomerService implements CustomerService {

    private static final int MAX_ID_ATTEMPTS = 10;

    private final CustomerRepository customers;
    private final Clock clock;

    DefaultCustomerService(CustomerRepository customers, Clock clock) {
        this.customers = customers;
        this.clock = clock;
    }

    @Override
    public Customer register(CustomerRequest request) {
        var entity = new CustomerEntity(
                nextId(),
                request.name().trim(),
                request.city().trim(),
                request.state().trim(),
                request.email().trim(),
                clock.instant());
        return customers.save(entity).toRecord();
    }

    @Override
    public Customer update(String id, CustomerRequest request) {
        var entity = find(id);
        entity.update(
                request.name().trim(),
                request.city().trim(),
                request.state().trim(),
                request.email().trim(),
                clock.instant());
        return customers.save(entity).toRecord();
    }

    @Override
    @Transactional(readOnly = true)
    public Customer get(String id) {
        return find(id).toRecord();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Customer> list() {
        return customers.findAllByOrderByCreatedAtDesc().stream().map(CustomerEntity::toRecord).toList();
    }

    private CustomerEntity find(String id) {
        return customers.findById(id).orElseThrow(() -> new NotFoundException("Customer " + id + " not found"));
    }

    /** Short ids are random; on the rare collision, draw again. */
    private String nextId() {
        for (int attempt = 0; attempt < MAX_ID_ATTEMPTS; attempt++) {
            var candidate = ShortId.generate();
            if (!customers.existsById(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique customer id");
    }
}

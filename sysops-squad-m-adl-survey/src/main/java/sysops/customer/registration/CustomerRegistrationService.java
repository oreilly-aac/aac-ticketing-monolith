package sysops.customer.registration;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registers new customers and lists the registered ones. */
@Service
public class CustomerRegistrationService {

    private final CustomerRegistrationRepository repository;
    private final CustomerIdGenerator idGenerator;

    public CustomerRegistrationService(CustomerRegistrationRepository repository, CustomerIdGenerator idGenerator) {
        this.repository = repository;
        this.idGenerator = idGenerator;
    }

    @Transactional
    public RegisteredCustomer register(CustomerRegistrationRequest request) {
        String id = idGenerator.next();
        while (repository.exists(id)) {
            id = idGenerator.next();
        }
        RegisteredCustomer customer = new RegisteredCustomer(
                id,
                request.name().trim(),
                request.city().trim(),
                request.state().trim().toUpperCase(),
                request.email().trim());
        repository.insert(customer);
        return customer;
    }

    @Transactional(readOnly = true)
    public List<RegisteredCustomer> listCustomers() {
        return repository.findAll();
    }
}

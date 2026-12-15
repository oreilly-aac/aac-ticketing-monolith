package sysops.customer.profile;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads and updates customer profiles. */
@Service
public class CustomerProfileService {

    private final CustomerProfileRepository repository;

    public CustomerProfileService(CustomerProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Optional<CustomerProfile> findProfile(String customerId) {
        return repository.findById(customerId);
    }

    /** Applies the update and returns the new profile, or empty when the customer is unknown. */
    @Transactional
    public Optional<CustomerProfile> updateProfile(String customerId, CustomerProfileUpdate update) {
        CustomerProfile profile = new CustomerProfile(
                customerId,
                update.name().trim(),
                update.city().trim(),
                update.state().trim().toUpperCase(),
                update.email().trim());
        int updated = repository.update(profile);
        return updated == 0 ? Optional.empty() : Optional.of(profile);
    }
}

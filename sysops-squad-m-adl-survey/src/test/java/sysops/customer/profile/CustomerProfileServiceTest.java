package sysops.customer.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;

class CustomerProfileServiceTest {

    private final CustomerProfileRepository repository = mock(CustomerProfileRepository.class);
    private final CustomerProfileService service = new CustomerProfileService(repository);

    @Test
    void updatesExistingProfile() {
        when(repository.update(any())).thenReturn(1);

        Optional<CustomerProfile> updated = service.updateProfile("ab12cd34",
                new CustomerProfileUpdate("Ada", "Houston", "tx", "ada@example.com"));

        assertThat(updated).contains(new CustomerProfile("ab12cd34", "Ada", "Houston", "TX", "ada@example.com"));
    }

    @Test
    void returnsEmptyForUnknownCustomer() {
        when(repository.update(any())).thenReturn(0);

        Optional<CustomerProfile> updated = service.updateProfile("nope",
                new CustomerProfileUpdate("Ada", "Houston", "TX", "ada@example.com"));

        assertThat(updated).isEmpty();
    }
}

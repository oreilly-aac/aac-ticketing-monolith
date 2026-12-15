package sysops.customer.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CustomerRegistrationServiceTest {

    private final CustomerRegistrationRepository repository = mock(CustomerRegistrationRepository.class);
    private final CustomerIdGenerator idGenerator = mock(CustomerIdGenerator.class);
    private final CustomerRegistrationService service = new CustomerRegistrationService(repository, idGenerator);

    @Test
    void registersCustomerWithGeneratedShortIdAndNormalizedFields() {
        when(idGenerator.next()).thenReturn("ab12cd34");
        when(repository.exists("ab12cd34")).thenReturn(false);

        RegisteredCustomer customer = service.register(
                new CustomerRegistrationRequest(" Ada Lovelace ", " Dallas ", "tx", " ada@example.com "));

        ArgumentCaptor<RegisteredCustomer> saved = ArgumentCaptor.forClass(RegisteredCustomer.class);
        verify(repository).insert(saved.capture());
        assertThat(saved.getValue()).isEqualTo(customer);
        assertThat(customer.id()).isEqualTo("ab12cd34");
        assertThat(customer.name()).isEqualTo("Ada Lovelace");
        assertThat(customer.city()).isEqualTo("Dallas");
        assertThat(customer.state()).isEqualTo("TX");
        assertThat(customer.email()).isEqualTo("ada@example.com");
    }

    @Test
    void retriesIdGenerationOnCollision() {
        when(idGenerator.next()).thenReturn("11111111", "22222222");
        when(repository.exists("11111111")).thenReturn(true);
        when(repository.exists("22222222")).thenReturn(false);

        RegisteredCustomer customer = service.register(
                new CustomerRegistrationRequest("Grace", "Austin", "TX", "grace@example.com"));

        assertThat(customer.id()).isEqualTo("22222222");
        verify(repository).insert(any());
    }

    @Test
    void generatedIdIsEightCharacters() {
        assertThat(new CustomerIdGenerator().next()).hasSize(8).matches("[0-9a-f]{8}");
    }
}

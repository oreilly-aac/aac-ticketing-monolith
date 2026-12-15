package com.penultimate.sysops.customer.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.penultimate.sysops.customer.CustomerRequest;
import com.penultimate.sysops.shared.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultCustomerServiceTest {

    private static final Instant NOW = Instant.parse("2026-09-11T12:00:00Z");

    @Mock
    private CustomerRepository repository;

    private DefaultCustomerService service;

    @BeforeEach
    void setUp() {
        service = new DefaultCustomerService(repository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void registerGeneratesShortIdAndTrimsFields() {
        when(repository.existsById(anyString())).thenReturn(false);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var customer = service.register(new CustomerRequest(" Ada Lovelace ", " Atlanta ", " GA ", " ada@example.com "));

        assertThat(customer.id()).hasSize(8).matches("[0-9a-f]{8}");
        assertThat(customer.name()).isEqualTo("Ada Lovelace");
        assertThat(customer.location()).isEqualTo("Atlanta, GA");
        assertThat(customer.email()).isEqualTo("ada@example.com");
        assertThat(customer.createdAt()).isEqualTo(NOW);
        assertThat(customer.updatedAt()).isEqualTo(NOW);
    }

    @Test
    void registerRetriesOnIdCollision() {
        when(repository.existsById(anyString())).thenReturn(true, false);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var customer = service.register(new CustomerRequest("Ada", "Atlanta", "GA", "ada@example.com"));

        assertThat(customer.id()).hasSize(8);
    }

    @Test
    void updateChangesProfileAndKeepsId() {
        var existing = new CustomerEntity("abcd1234", "Ada", "Atlanta", "GA", "ada@example.com", NOW.minusSeconds(3600));
        when(repository.findById("abcd1234")).thenReturn(Optional.of(existing));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var updated = service.update("abcd1234", new CustomerRequest("Ada L.", "Austin", "TX", "ada@new.example"));

        assertThat(updated.id()).isEqualTo("abcd1234");
        assertThat(updated.name()).isEqualTo("Ada L.");
        assertThat(updated.location()).isEqualTo("Austin, TX");
        assertThat(updated.createdAt()).isEqualTo(NOW.minusSeconds(3600));
        assertThat(updated.updatedAt()).isEqualTo(NOW);
    }

    @Test
    void unknownCustomerIsNotFound() {
        when(repository.findById("nope0000")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get("nope0000"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("nope0000");
    }
}

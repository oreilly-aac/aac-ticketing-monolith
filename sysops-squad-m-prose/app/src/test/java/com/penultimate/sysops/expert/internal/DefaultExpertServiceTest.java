package com.penultimate.sysops.expert.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.penultimate.sysops.expert.ExpertStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class DefaultExpertServiceTest {

    private static final Instant NOW = Instant.parse("2026-09-11T12:00:00Z");

    @Mock
    private ExpertRepository repository;

    private DefaultExpertService service;

    @BeforeEach
    void setUp() {
        service = new DefaultExpertService(repository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void prefersExpertInSameCity() {
        var atlanta = expert(1L, "Atlanta", "GA");
        when(repository.findByStatusAndCityIgnoreCaseAndStateIgnoreCaseOrderByIdAsc(ExpertStatus.AVAILABLE, "Atlanta", "GA"))
                .thenReturn(List.of(atlanta));

        var match = service.findAvailableNear("Atlanta", "GA");

        assertThat(match).isPresent();
        assertThat(match.get().id()).isEqualTo(1L);
    }

    @Test
    void fallsBackToSameState() {
        var savannah = expert(2L, "Savannah", "GA");
        when(repository.findByStatusAndCityIgnoreCaseAndStateIgnoreCaseOrderByIdAsc(ExpertStatus.AVAILABLE, "Macon", "GA"))
                .thenReturn(List.of());
        when(repository.findByStatusAndStateIgnoreCaseOrderByIdAsc(ExpertStatus.AVAILABLE, "GA"))
                .thenReturn(List.of(savannah));

        var match = service.findAvailableNear("Macon", "GA");

        assertThat(match).isPresent();
        assertThat(match.get().location()).isEqualTo("Savannah, GA");
    }

    @Test
    void emptyWhenNobodyIsAvailableNearby() {
        when(repository.findByStatusAndCityIgnoreCaseAndStateIgnoreCaseOrderByIdAsc(any(), any(), any()))
                .thenReturn(List.of());
        when(repository.findByStatusAndStateIgnoreCaseOrderByIdAsc(any(), any())).thenReturn(List.of());

        assertThat(service.findAvailableNear("Boise", "ID")).isEmpty();
    }

    @Test
    void updateStatusPersistsNewStatusAndTimestamp() {
        var entity = expert(1L, "Atlanta", "GA");
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var updated = service.updateStatus(1L, ExpertStatus.ASSIGNED);

        assertThat(updated.status()).isEqualTo(ExpertStatus.ASSIGNED);
        assertThat(updated.updatedAt()).isEqualTo(NOW);
    }

    /** Entities are normally loaded from the seed migration; build one reflectively for the unit test. */
    static ExpertEntity expert(long id, String city, String state) {
        var entity = new ExpertEntity();
        ReflectionTestUtils.setField(entity, "id", id);
        ReflectionTestUtils.setField(entity, "name", "Expert " + id);
        ReflectionTestUtils.setField(entity, "email", "expert" + id + "@example.com");
        ReflectionTestUtils.setField(entity, "city", city);
        ReflectionTestUtils.setField(entity, "state", state);
        ReflectionTestUtils.setField(entity, "status", ExpertStatus.AVAILABLE);
        ReflectionTestUtils.setField(entity, "updatedAt", NOW.minusSeconds(60));
        return entity;
    }
}

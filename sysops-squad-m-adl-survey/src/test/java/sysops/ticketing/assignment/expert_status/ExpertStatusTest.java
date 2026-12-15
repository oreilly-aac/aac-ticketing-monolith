package sysops.ticketing.assignment.expert_status;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class ExpertStatusTest {

    private final ExpertStatusRepository repository = mock(ExpertStatusRepository.class);
    private final ExpertStatus expertStatus = new ExpertStatus(repository);

    private final Expert dallas = new Expert(1L, "W. M. Richards", "wmrichards1@gmail.com", "Dallas", "TX",
            ExpertAvailability.AVAILABLE);
    private final Expert austin = new Expert(2L, "Sam Patel", "sam@example.com", "Austin", "TX",
            ExpertAvailability.AVAILABLE);

    @Test
    void prefersAnAvailableExpertInTheSameCity() {
        when(repository.findAvailableInCity("Dallas", "TX")).thenReturn(List.of(dallas));

        assertThat(expertStatus.findAvailableExpert("Dallas", "TX")).contains(dallas);
    }

    @Test
    void fallsBackToAnAvailableExpertInTheSameState() {
        when(repository.findAvailableInCity("Houston", "TX")).thenReturn(List.of());
        when(repository.findAvailableInState("TX")).thenReturn(List.of(austin));

        assertThat(expertStatus.findAvailableExpert("Houston", "TX")).contains(austin);
    }

    @Test
    void returnsEmptyWhenNobodyIsAvailableNearby() {
        when(repository.findAvailableInCity("Boston", "MA")).thenReturn(List.of());
        when(repository.findAvailableInState("MA")).thenReturn(List.of());

        assertThat(expertStatus.findAvailableExpert("Boston", "MA")).isEmpty();
    }

    @Test
    void marksExpertsAssignedAndAvailable() {
        when(repository.updateStatus(1L, ExpertAvailability.ASSIGNED)).thenReturn(1);
        when(repository.updateStatus(1L, ExpertAvailability.AVAILABLE)).thenReturn(1);
        when(repository.updateStatus(99L, ExpertAvailability.AVAILABLE)).thenReturn(0);

        assertThat(expertStatus.markAssigned(1L)).isTrue();
        assertThat(expertStatus.markAvailable(1L)).isTrue();
        assertThat(expertStatus.markAvailable(99L)).isFalse();
        verify(repository).updateStatus(1L, ExpertAvailability.ASSIGNED);
        verify(repository).updateStatus(1L, ExpertAvailability.AVAILABLE);
    }

    @Test
    void findsExpertById() {
        when(repository.findById(2L)).thenReturn(Optional.of(austin));

        assertThat(expertStatus.findExpert(2L)).contains(austin);
    }
}

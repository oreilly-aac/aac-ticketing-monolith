package sysops.ticketing.assignment.expert_status;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tracks expert availability. Other components consult it to find an available expert near a
 * location and to flip an expert between ASSIGNED and AVAILABLE.
 */
@Service
public class ExpertStatus {

    private final ExpertStatusRepository repository;

    public ExpertStatus(ExpertStatusRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Expert> listExperts() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Expert> findExpert(long expertId) {
        return repository.findById(expertId);
    }

    /**
     * Finds an available expert for a location: an expert in the same city and state wins,
     * otherwise any available expert in the same state.
     */
    @Transactional(readOnly = true)
    public Optional<Expert> findAvailableExpert(String city, String state) {
        List<Expert> inCity = repository.findAvailableInCity(city, state);
        if (!inCity.isEmpty()) {
            return Optional.of(inCity.getFirst());
        }
        return repository.findAvailableInState(state).stream().findFirst();
    }

    @Transactional
    public boolean markAssigned(long expertId) {
        return updateStatus(expertId, ExpertAvailability.ASSIGNED);
    }

    @Transactional
    public boolean markAvailable(long expertId) {
        return updateStatus(expertId, ExpertAvailability.AVAILABLE);
    }

    /** Returns false when the expert does not exist. */
    @Transactional
    public boolean updateStatus(long expertId, ExpertAvailability status) {
        return repository.updateStatus(expertId, status) > 0;
    }
}

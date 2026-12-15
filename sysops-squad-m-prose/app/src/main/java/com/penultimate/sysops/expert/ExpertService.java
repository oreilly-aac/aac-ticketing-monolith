package com.penultimate.sysops.expert;

import java.util.List;
import java.util.Optional;

/** Public API of the expert module. */
public interface ExpertService {

    /** All experts, ordered by id. */
    List<Expert> list();

    /** Returns the expert or throws {@link com.penultimate.sysops.shared.NotFoundException}. */
    Expert get(long id);

    /**
     * Finds an available expert near the given location. Exact city and state
     * match is preferred; otherwise any available expert in the same state.
     * The lowest id wins ties so results are deterministic.
     */
    Optional<Expert> findAvailableNear(String city, String state);

    /** Sets the expert's status (assigned or available) and returns the updated expert. */
    Expert updateStatus(long id, ExpertStatus status);
}

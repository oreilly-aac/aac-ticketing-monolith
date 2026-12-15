package com.penultimate.sysops.expert.internal;

import com.penultimate.sysops.expert.Expert;
import com.penultimate.sysops.expert.ExpertService;
import com.penultimate.sysops.expert.ExpertStatus;
import com.penultimate.sysops.shared.NotFoundException;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class DefaultExpertService implements ExpertService {

    private final ExpertRepository experts;
    private final Clock clock;

    DefaultExpertService(ExpertRepository experts, Clock clock) {
        this.experts = experts;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Expert> list() {
        return experts.findAllByOrderByIdAsc().stream().map(ExpertEntity::toRecord).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Expert get(long id) {
        return find(id).toRecord();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Expert> findAvailableNear(String city, String state) {
        var sameCity = experts.findByStatusAndCityIgnoreCaseAndStateIgnoreCaseOrderByIdAsc(
                ExpertStatus.AVAILABLE, city.trim(), state.trim());
        if (!sameCity.isEmpty()) {
            return Optional.of(sameCity.getFirst().toRecord());
        }
        var sameState = experts.findByStatusAndStateIgnoreCaseOrderByIdAsc(ExpertStatus.AVAILABLE, state.trim());
        return sameState.stream().findFirst().map(ExpertEntity::toRecord);
    }

    @Override
    public Expert updateStatus(long id, ExpertStatus status) {
        var entity = find(id);
        entity.setStatus(status, clock.instant());
        return experts.save(entity).toRecord();
    }

    private ExpertEntity find(long id) {
        return experts.findById(id).orElseThrow(() -> new NotFoundException("Expert " + id + " not found"));
    }
}

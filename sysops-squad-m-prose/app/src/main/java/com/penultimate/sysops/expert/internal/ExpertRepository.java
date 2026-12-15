package com.penultimate.sysops.expert.internal;

import com.penultimate.sysops.expert.ExpertStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface ExpertRepository extends JpaRepository<ExpertEntity, Long> {

    List<ExpertEntity> findAllByOrderByIdAsc();

    List<ExpertEntity> findByStatusAndCityIgnoreCaseAndStateIgnoreCaseOrderByIdAsc(
            ExpertStatus status, String city, String state);

    List<ExpertEntity> findByStatusAndStateIgnoreCaseOrderByIdAsc(ExpertStatus status, String state);
}

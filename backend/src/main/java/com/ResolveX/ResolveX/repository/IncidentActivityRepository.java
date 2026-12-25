package com.ResolveX.ResolveX.repository;

import com.ResolveX.ResolveX.entity.IncidentActivity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentActivityRepository extends JpaRepository<IncidentActivity, Long> {

    List<IncidentActivity> findByIncident_IdOrderByCreatedAtDescIdDesc(Long incidentId);

    List<IncidentActivity> findByIncident_IdAndActivityTypeNotOrderByCreatedAtDescIdDesc(
            Long incidentId,
            String excludedActivityType
    );

    boolean existsByIncident_Id(Long incidentId);
}

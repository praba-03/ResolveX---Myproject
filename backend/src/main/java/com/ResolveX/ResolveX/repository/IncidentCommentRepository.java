package com.ResolveX.ResolveX.repository;

import com.ResolveX.ResolveX.entity.IncidentComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentCommentRepository extends JpaRepository<IncidentComment, Long> {

    List<IncidentComment> findByIncident_IdOrderByCreatedAtAscIdAsc(Long incidentId);

    List<IncidentComment> findByIncident_IdAndInternalFalseOrderByCreatedAtAscIdAsc(Long incidentId);

    boolean existsByIncident_Id(Long incidentId);
}

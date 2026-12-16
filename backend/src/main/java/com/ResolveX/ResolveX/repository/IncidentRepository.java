package com.ResolveX.ResolveX.repository;

import com.ResolveX.ResolveX.entity.Incident;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentRepository extends JpaRepository<Incident, Long> {

    List<Incident> findByOwner_Email(String email);

    List<Incident> findByTechnician_Email(String email);
}

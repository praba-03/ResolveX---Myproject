
package com.ResolveX.ResolveX.repository;

import com.ResolveX.ResolveX.entity.Technician;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TechnicianRepository extends JpaRepository<Technician, Long> {

    List<Technician> findByAvailableTrue();

    boolean existsByEmail(String email);
}

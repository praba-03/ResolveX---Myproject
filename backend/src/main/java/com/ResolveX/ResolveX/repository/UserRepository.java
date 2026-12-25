
package com.ResolveX.ResolveX.repository;

import com.ResolveX.ResolveX.entity.User;
import com.ResolveX.ResolveX.entity.UserRole;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findByRoleAndEnabledTrue(UserRole role);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select user
            from User user
            where user.role = :role and user.enabled = true
            order by user.id
            """)
    List<User> findEnabledUsersByRoleForUpdate(@Param("role") UserRole role);
}

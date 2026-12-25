package com.ResolveX.ResolveX.repository;

import com.ResolveX.ResolveX.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipient_EmailOrderByCreatedAtDescIdDesc(String email);

    List<Notification> findByRecipient_EmailAndReadAtIsNullOrderByCreatedAtDescIdDesc(String email);

    long countByRecipient_EmailAndReadAtIsNull(String email);

    boolean existsByDedupeKey(String dedupeKey);

    @Modifying
    @Query("""
            update Notification notification
            set notification.readAt = :readAt
            where notification.recipient.email = :email
              and notification.readAt is null
            """)
    int markAllReadByRecipientEmail(
            @Param("email") String email,
            @Param("readAt") LocalDateTime readAt
    );

    @Modifying
    @Query("""
            update Notification notification
            set notification.incident = null
            where notification.incident.id = :incidentId
            """)
    int detachIncident(@Param("incidentId") Long incidentId);
}

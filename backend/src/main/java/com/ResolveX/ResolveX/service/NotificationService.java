package com.ResolveX.ResolveX.service;

import com.ResolveX.ResolveX.entity.Incident;
import com.ResolveX.ResolveX.entity.Notification;
import com.ResolveX.ResolveX.entity.Technician;
import com.ResolveX.ResolveX.entity.User;
import com.ResolveX.ResolveX.entity.UserRole;
import com.ResolveX.ResolveX.repository.NotificationRepository;
import com.ResolveX.ResolveX.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final TransactionTemplate requiresNewTransaction;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            PlatformTransactionManager transactionManager
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.requiresNewTransaction = new TransactionTemplate(transactionManager);
        this.requiresNewTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public boolean createIfAbsent(
            User recipient,
            Incident incident,
            String type,
            String title,
            String message,
            String dedupeKey
    ) {
        if (recipient == null || !recipient.isEnabled()) {
            return false;
        }
        String normalizedKey = truncate(dedupeKey, 150);
        if (notificationRepository.existsByDedupeKey(normalizedKey)) {
            return false;
        }

        try {
            Boolean created = requiresNewTransaction.execute(status -> {
                if (notificationRepository.existsByDedupeKey(normalizedKey)) {
                    return false;
                }
                notificationRepository.saveAndFlush(new Notification(
                        recipient,
                        incident,
                        truncate(type, 64),
                        truncate(title, 200),
                        truncate(message, 1000),
                        normalizedKey
                ));
                return true;
            });
            return Boolean.TRUE.equals(created);
        } catch (DataIntegrityViolationException duplicate) {
            return false;
        }
    }

    public void notifyUsers(
            Collection<User> recipients,
            User excludedActor,
            Incident incident,
            String type,
            String title,
            String message,
            String dedupePrefix
    ) {
        Map<Long, User> uniqueRecipients = new LinkedHashMap<>();
        for (User recipient : recipients) {
            if (recipient == null || !recipient.isEnabled()) {
                continue;
            }
            if (excludedActor != null && excludedActor.getId().equals(recipient.getId())) {
                continue;
            }
            uniqueRecipients.putIfAbsent(recipient.getId(), recipient);
        }

        for (User recipient : uniqueRecipients.values()) {
            createIfAbsent(
                    recipient,
                    incident,
                    type,
                    title,
                    message,
                    dedupePrefix + ":u:" + recipient.getId()
            );
        }
    }

    public List<User> getEnabledAdmins() {
        return userRepository.findByRoleAndEnabledTrue(UserRole.ADMIN);
    }

    public Optional<User> findTechnicianUser(Technician technician) {
        if (technician == null || technician.getEmail() == null) {
            return Optional.empty();
        }
        return userRepository.findByEmail(technician.getEmail());
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}

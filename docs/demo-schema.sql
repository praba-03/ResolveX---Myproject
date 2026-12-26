-- ResolveX Isolated Demo Database Schema (MySQL 8.0+ / InnoDB / utf8mb4)
--
-- PURPOSE:
--   Documentation and setup reference matching the verified 6-table `resolvex_demo`
--   schema validated by Hibernate ORM 7.4.15.Final (`spring.jpa.hibernate.ddl-auto=validate`)
--   under Spring Boot 4.2.0 and MySQL 8.0.46.
--
-- SAFETY NOTICE:
--   - Apply this file ONLY to a brand-new, empty, isolated demo database (`resolvex_demo`).
--   - Do NOT execute this file against an existing populated database (`resolvex_db`).
--   - Flyway remains disabled (`spring.flyway.enabled=false`).
--   - Contains NO demo credentials and NO seed data.
--
-- PREREQUISITE:
--   CREATE DATABASE resolvex_demo
--   CHARACTER SET utf8mb4
--   COLLATE utf8mb4_unicode_ci;
--   USE resolvex_demo;
--
-- NOTE:
--   Priority management uses the fixed application catalog (`PriorityCatalog`) and
--   the `incidents.priority` column; no separate priorities table is required.
--   Execution order: users, technicians -> incidents -> incident_comments, incident_activity, notifications.

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role ENUM('ADMIN','USER','TECHNICIAN') NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    INDEX idx_users_role_enabled (role, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE technicians (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    specialization VARCHAR(255) NULL,
    available BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uk_technicians_email UNIQUE (email),
    INDEX idx_technicians_available (available)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE incidents (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    status VARCHAR(255) NOT NULL,
    priority VARCHAR(255) NOT NULL,
    category VARCHAR(255) NOT NULL,
    technician_id BIGINT NULL,
    owner_id BIGINT NULL,
    updated_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_incidents_technician
        FOREIGN KEY (technician_id) REFERENCES technicians (id) ON DELETE SET NULL,
    CONSTRAINT fk_incidents_owner
        FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE RESTRICT,
    INDEX idx_incidents_owner (owner_id),
    INDEX idx_incidents_technician (technician_id),
    INDEX idx_incidents_status_priority (status, priority)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE incident_comments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    incident_id BIGINT NOT NULL,
    author_id BIGINT NOT NULL,
    body VARCHAR(4000) NOT NULL,
    is_internal BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_incident_comments_incident
        FOREIGN KEY (incident_id) REFERENCES incidents (id) ON DELETE RESTRICT,
    CONSTRAINT fk_incident_comments_author
        FOREIGN KEY (author_id) REFERENCES users (id) ON DELETE RESTRICT,
    INDEX idx_comments_incident_created (incident_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE incident_activity (
    id BIGINT NOT NULL AUTO_INCREMENT,
    incident_id BIGINT NOT NULL,
    actor_id BIGINT NULL,
    activity_type VARCHAR(64) NOT NULL,
    message VARCHAR(500) NOT NULL,
    metadata_json JSON NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_incident_activity_incident
        FOREIGN KEY (incident_id) REFERENCES incidents (id) ON DELETE RESTRICT,
    CONSTRAINT fk_incident_activity_actor
        FOREIGN KEY (actor_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_activity_incident_created (incident_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    recipient_user_id BIGINT NOT NULL,
    incident_id BIGINT NULL,
    type VARCHAR(64) NOT NULL,
    title VARCHAR(200) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    dedupe_key VARCHAR(150) NOT NULL,
    read_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_notifications_dedupe_key UNIQUE (dedupe_key),
    CONSTRAINT fk_notifications_recipient
        FOREIGN KEY (recipient_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_notifications_incident
        FOREIGN KEY (incident_id) REFERENCES incidents (id) ON DELETE SET NULL,
    INDEX idx_notifications_recipient_read_created (recipient_user_id, read_at, created_at),
    INDEX idx_notifications_incident (incident_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

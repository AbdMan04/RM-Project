-- =====================================================================
--  University Resource Management System (RMS) - Database schema
--  Target : MySQL 8.0+ (InnoDB, utf8mb4)
--  Usage  : mysql -u root -p rms_db < database/schema.sql
--           (re-runnable: drops and recreates every table)
-- =====================================================================

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS reservation_history;
DROP TABLE IF EXISTS reservations;
DROP TABLE IF EXISTS maintenance_schedules;
DROP TABLE IF EXISTS resource_authorizations;
DROP TABLE IF EXISTS laboratories;
DROP TABLE IF EXISTS computer_workstations;
DROP TABLE IF EXISTS scientific_equipment;
DROP TABLE IF EXISTS meeting_rooms;
DROP TABLE IF EXISTS resources;
DROP TABLE IF EXISTS resource_categories;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS departments;
DROP TABLE IF EXISTS faculties;
DROP TABLE IF EXISTS system_settings;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
--  Organisation: faculties and their departments
-- ---------------------------------------------------------------------
CREATE TABLE faculties (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(120) NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_faculties_name UNIQUE (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE departments (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    faculty_id  INT          NOT NULL,
    name        VARCHAR(120) NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_departments_faculty_name UNIQUE (faculty_id, name),
    CONSTRAINT fk_departments_faculty FOREIGN KEY (faculty_id)
        REFERENCES faculties (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
--  Users (faculty is derived from the department -> no redundancy)
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    full_name      VARCHAR(100) NOT NULL,
    email          VARCHAR(150) NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,            -- BCrypt hash, never the plain password
    university_id  VARCHAR(20)  NOT NULL,
    department_id  INT          NOT NULL,
    role           ENUM ('STUDENT', 'FACULTY', 'LAB_ADMIN', 'SYSTEM_ADMIN') NOT NULL DEFAULT 'STUDENT',
    status         ENUM ('ACTIVE', 'BLOCKED')                               NOT NULL DEFAULT 'ACTIVE',
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT uq_users_university_id UNIQUE (university_id),
    CONSTRAINT fk_users_department FOREIGN KEY (department_id)
        REFERENCES departments (id) ON DELETE RESTRICT,
    INDEX idx_users_role (role),
    INDEX idx_users_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
--  Resources: one common table + one table per resource type
--  (class-table inheritance, mirrors the Factory Method class hierarchy)
-- ---------------------------------------------------------------------
CREATE TABLE resource_categories (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(80)  NOT NULL,
    description  VARCHAR(255) NULL,
    CONSTRAINT uq_categories_name UNIQUE (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE resources (
    id                   INT AUTO_INCREMENT PRIMARY KEY,
    name                 VARCHAR(120)  NOT NULL,
    description          TEXT          NULL,
    resource_type        ENUM ('LABORATORY', 'COMPUTER_WORKSTATION', 'SCIENTIFIC_EQUIPMENT', 'MEETING_ROOM') NOT NULL,
    category_id          INT           NULL,
    department_id        INT           NOT NULL,
    location             VARCHAR(160)  NOT NULL,
    capacity             INT           NULL,
    status               ENUM ('AVAILABLE', 'UNAVAILABLE', 'UNDER_MAINTENANCE', 'INACTIVE') NOT NULL DEFAULT 'AVAILABLE',
    open_time            TIME          NOT NULL,      -- operating hours (daily)
    close_time           TIME          NOT NULL,
    image_path           VARCHAR(255)  NULL,          -- file name inside the upload folder
    access_level         ENUM ('ALL_USERS', 'FACULTY_ONLY') NOT NULL DEFAULT 'ALL_USERS',
    own_department_only  BOOLEAN       NOT NULL DEFAULT FALSE,
    created_by           INT           NULL,
    created_at           TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_resources_capacity CHECK (capacity IS NULL OR capacity > 0),
    CONSTRAINT chk_resources_hours CHECK (close_time > open_time),
    CONSTRAINT fk_resources_category FOREIGN KEY (category_id)
        REFERENCES resource_categories (id) ON DELETE SET NULL,
    CONSTRAINT fk_resources_department FOREIGN KEY (department_id)
        REFERENCES departments (id) ON DELETE RESTRICT,
    CONSTRAINT fk_resources_created_by FOREIGN KEY (created_by)
        REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_resources_type (resource_type),
    INDEX idx_resources_status (status),
    INDEX idx_resources_department (department_id),
    INDEX idx_resources_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE laboratories (
    resource_id             INT          PRIMARY KEY,
    lab_number              VARCHAR(30)  NOT NULL,
    supervisor              VARCHAR(120) NOT NULL,
    available_workstations  INT          NOT NULL DEFAULT 0,
    supported_activities    TEXT         NULL,
    CONSTRAINT chk_labs_workstations CHECK (available_workstations >= 0),
    CONSTRAINT fk_labs_resource FOREIGN KEY (resource_id)
        REFERENCES resources (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE computer_workstations (
    resource_id         INT          PRIMARY KEY,
    specifications      TEXT         NOT NULL,
    installed_software  TEXT         NULL,
    operating_system    VARCHAR(80)  NOT NULL,
    CONSTRAINT fk_workstations_resource FOREIGN KEY (resource_id)
        REFERENCES resources (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE scientific_equipment (
    resource_id             INT          PRIMARY KEY,
    equipment_model         VARCHAR(120) NOT NULL,
    serial_number           VARCHAR(80)  NOT NULL,
    usage_instructions      TEXT         NULL,
    required_training       TEXT         NULL,
    authorization_required  BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_equipment_serial UNIQUE (serial_number),
    CONSTRAINT fk_equipment_resource FOREIGN KEY (resource_id)
        REFERENCES resources (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE meeting_rooms (
    resource_id       INT          PRIMARY KEY,
    room_number       VARCHAR(30)  NOT NULL,
    seating_capacity  INT          NOT NULL,
    facilities        TEXT         NULL,
    CONSTRAINT chk_rooms_seating CHECK (seating_capacity > 0),
    CONSTRAINT fk_rooms_resource FOREIGN KEY (resource_id)
        REFERENCES resources (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Users who completed the training required for a piece of equipment
CREATE TABLE resource_authorizations (
    user_id      INT       NOT NULL,
    resource_id  INT       NOT NULL,
    granted_by   INT       NULL,
    granted_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, resource_id),
    CONSTRAINT fk_auth_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_auth_resource FOREIGN KEY (resource_id)
        REFERENCES resources (id) ON DELETE CASCADE,
    CONSTRAINT fk_auth_granted_by FOREIGN KEY (granted_by)
        REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_auth_resource (resource_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
--  Maintenance schedules
-- ---------------------------------------------------------------------
CREATE TABLE maintenance_schedules (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    resource_id     INT          NOT NULL,
    start_datetime  DATETIME     NOT NULL,
    end_datetime    DATETIME     NOT NULL,
    description     VARCHAR(500) NOT NULL,
    status          ENUM ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'SCHEDULED',
    scheduled_by    INT          NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_maintenance_period CHECK (end_datetime > start_datetime),
    CONSTRAINT fk_maintenance_resource FOREIGN KEY (resource_id)
        REFERENCES resources (id) ON DELETE CASCADE,
    CONSTRAINT fk_maintenance_user FOREIGN KEY (scheduled_by)
        REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_maintenance_resource_period (resource_id, start_datetime, end_datetime),
    INDEX idx_maintenance_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
--  Reservations + full status/approval history
-- ---------------------------------------------------------------------
CREATE TABLE reservations (
    id                INT AUTO_INCREMENT PRIMARY KEY,
    resource_id       INT          NOT NULL,
    user_id           INT          NOT NULL,
    reservation_date  DATE         NOT NULL,
    start_time        TIME         NOT NULL,
    end_time          TIME         NOT NULL,
    purpose           ENUM ('STUDY', 'TEACHING', 'RESEARCH', 'MEETING', 'OTHER') NOT NULL,
    notes             VARCHAR(500) NULL,
    status            ENUM ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'COMPLETED') NOT NULL DEFAULT 'PENDING',
    status_reason     VARCHAR(500) NULL,             -- rejection / cancellation reason
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_reservations_period CHECK (end_time > start_time),
    CONSTRAINT fk_reservations_resource FOREIGN KEY (resource_id)
        REFERENCES resources (id) ON DELETE CASCADE,
    CONSTRAINT fk_reservations_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    -- used by the overlap check (resource + day + time range)
    INDEX idx_reservations_slot (resource_id, reservation_date, start_time, end_time),
    INDEX idx_reservations_user_status (user_id, status),
    INDEX idx_reservations_status_date (status, reservation_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE reservation_history (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    reservation_id  INT          NOT NULL,
    old_status      ENUM ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'COMPLETED') NULL,
    new_status      ENUM ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'COMPLETED') NOT NULL,
    changed_by      INT          NULL,               -- NULL = changed automatically by the system
    reason          VARCHAR(500) NULL,
    changed_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_history_reservation FOREIGN KEY (reservation_id)
        REFERENCES reservations (id) ON DELETE CASCADE,
    CONSTRAINT fk_history_user FOREIGN KEY (changed_by)
        REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_history_reservation (reservation_id, changed_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
--  System-wide settings (key/value)
-- ---------------------------------------------------------------------
CREATE TABLE system_settings (
    setting_key    VARCHAR(60)  PRIMARY KEY,
    setting_value  VARCHAR(255) NOT NULL,
    description    VARCHAR(255) NULL,
    updated_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

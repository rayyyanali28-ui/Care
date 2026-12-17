-- ============================================================================
-- CareWeave - MySQL 8 Relational Database Schema
-- Project: Collaborative Post-Hospitalization Family Care Coordination Platform
-- Tagline: Care is shared. Responsibility is clear.
-- Compatible with MySQL 8.0+ and MySQL Workbench
-- ============================================================================

CREATE DATABASE IF NOT EXISTS careweave
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE careweave;

-- 1. USERS
CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    phone_number VARCHAR(30) NULL,
    role VARCHAR(30) NOT NULL COMMENT 'FAMILY_ADMIN, FAMILY_MEMBER, PATIENT',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    INDEX idx_users_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. FAMILIES
CREATE TABLE IF NOT EXISTS families (
    id BIGINT NOT NULL AUTO_INCREMENT,
    family_name VARCHAR(150) NOT NULL,
    invite_code VARCHAR(20) NOT NULL,
    care_summary TEXT NULL,
    reminder_minutes_before INT NOT NULL DEFAULT 15,
    overdue_grace_minutes INT NOT NULL DEFAULT 15,
    request_escalation_minutes INT NOT NULL DEFAULT 10,
    created_by_user_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_families_invite_code UNIQUE (invite_code),
    CONSTRAINT fk_families_created_by FOREIGN KEY (created_by_user_id) REFERENCES users (id),
    INDEX idx_families_invite_code (invite_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. FAMILY MEMBERS (Workspace Membership & Isolation Mapping)
CREATE TABLE IF NOT EXISTS family_members (
    id BIGINT NOT NULL AUTO_INCREMENT,
    family_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    member_role VARCHAR(30) NOT NULL COMMENT 'FAMILY_ADMIN, FAMILY_MEMBER, PATIENT',
    relationship_label VARCHAR(80) NULL,
    is_primary_contact BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    joined_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_family_member_pair UNIQUE (family_id, user_id),
    CONSTRAINT fk_fm_family FOREIGN KEY (family_id) REFERENCES families (id) ON DELETE CASCADE,
    CONSTRAINT fk_fm_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_fm_family_id (family_id),
    INDEX idx_fm_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. PATIENTS
CREATE TABLE IF NOT EXISTS patients (
    id BIGINT NOT NULL AUTO_INCREMENT,
    family_id BIGINT NOT NULL,
    user_id BIGINT NULL,
    full_name VARCHAR(120) NOT NULL,
    age INT NULL,
    gender VARCHAR(30) NULL,
    blood_group VARCHAR(10) NULL,
    discharge_date DATE NULL,
    hospital_name VARCHAR(160) NULL,
    primary_condition VARCHAR(200) NULL,
    care_instructions TEXT NULL,
    allergies TEXT NULL,
    mobility_notes TEXT NULL,
    emergency_contact_name VARCHAR(120) NULL,
    emergency_contact_phone VARCHAR(30) NULL,
    doctor_name VARCHAR(120) NULL,
    doctor_phone VARCHAR(30) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_patients_family UNIQUE (family_id),
    CONSTRAINT fk_patients_family FOREIGN KEY (family_id) REFERENCES families (id) ON DELETE CASCADE,
    CONSTRAINT fk_patients_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_patients_family_id (family_id),
    INDEX idx_patients_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. CARE TASKS
CREATE TABLE IF NOT EXISTS care_tasks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    family_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    title VARCHAR(180) NOT NULL,
    description TEXT NULL,
    category VARCHAR(40) NOT NULL,
    priority VARCHAR(20) NOT NULL,
    critical_task BOOLEAN NOT NULL DEFAULT FALSE,
    scheduled_date DATE NOT NULL,
    scheduled_time TIME NOT NULL,
    assigned_caregiver_id BIGINT NULL,
    created_by_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    reminder_sent BOOLEAN NOT NULL DEFAULT FALSE,
    overdue_notified BOOLEAN NOT NULL DEFAULT FALSE,
    escalated BOOLEAN NOT NULL DEFAULT FALSE,
    caregiver_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    patient_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    patient_confirmed_at DATETIME(6) NULL,
    completed_at DATETIME(6) NULL,
    completed_by_id BIGINT NULL,
    completion_notes TEXT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_tasks_family FOREIGN KEY (family_id) REFERENCES families (id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks_patient FOREIGN KEY (patient_id) REFERENCES patients (id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks_assigned_caregiver FOREIGN KEY (assigned_caregiver_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_tasks_created_by FOREIGN KEY (created_by_id) REFERENCES users (id),
    CONSTRAINT fk_tasks_completed_by FOREIGN KEY (completed_by_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_tasks_family_date (family_id, scheduled_date),
    INDEX idx_tasks_family_status (family_id, status),
    INDEX idx_tasks_assigned (assigned_caregiver_id),
    INDEX idx_tasks_patient (patient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. AVAILABILITY
CREATE TABLE IF NOT EXISTS availability (
    id BIGINT NOT NULL AUTO_INCREMENT,
    family_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL COMMENT 'AVAILABLE, BUSY, SLEEPING, OFFLINE',
    status_note VARCHAR(255) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_availability_family_user UNIQUE (family_id, user_id),
    CONSTRAINT fk_avail_family FOREIGN KEY (family_id) REFERENCES families (id) ON DELETE CASCADE,
    CONSTRAINT fk_avail_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_avail_family_status (family_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. AVAILABILITY SLOTS (Recurring Weekly Windows)
CREATE TABLE IF NOT EXISTS availability_slots (
    id BIGINT NOT NULL AUTO_INCREMENT,
    availability_id BIGINT NOT NULL,
    family_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    day_of_week VARCHAR(15) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    slot_status VARCHAR(20) NOT NULL,
    label VARCHAR(100) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_slots_availability FOREIGN KEY (availability_id) REFERENCES availability (id) ON DELETE CASCADE,
    CONSTRAINT fk_slots_family FOREIGN KEY (family_id) REFERENCES families (id) ON DELETE CASCADE,
    CONSTRAINT fk_slots_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_slots_family_user (family_id, user_id),
    INDEX idx_slots_day (day_of_week)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. PATIENT REQUESTS
CREATE TABLE IF NOT EXISTS patient_requests (
    id BIGINT NOT NULL AUTO_INCREMENT,
    family_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    requested_by_user_id BIGINT NOT NULL,
    category VARCHAR(40) NOT NULL,
    priority VARCHAR(20) NOT NULL,
    details TEXT NULL,
    status VARCHAR(30) NOT NULL,
    routed_caregiver_id BIGINT NULL,
    accepted_by_id BIGINT NULL,
    accepted_at DATETIME(6) NULL,
    resolved_by_id BIGINT NULL,
    resolved_at DATETIME(6) NULL,
    resolution_notes TEXT NULL,
    escalated BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_pr_family FOREIGN KEY (family_id) REFERENCES families (id) ON DELETE CASCADE,
    CONSTRAINT fk_pr_patient FOREIGN KEY (patient_id) REFERENCES patients (id) ON DELETE CASCADE,
    CONSTRAINT fk_pr_requested_by FOREIGN KEY (requested_by_user_id) REFERENCES users (id),
    CONSTRAINT fk_pr_routed_caregiver FOREIGN KEY (routed_caregiver_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_pr_accepted_by FOREIGN KEY (accepted_by_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_pr_resolved_by FOREIGN KEY (resolved_by_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_pr_family_status (family_id, status),
    INDEX idx_pr_patient (patient_id),
    INDEX idx_pr_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. NOTIFICATIONS
CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    family_id BIGINT NOT NULL,
    recipient_user_id BIGINT NOT NULL,
    type VARCHAR(40) NOT NULL,
    title VARCHAR(180) NOT NULL,
    message TEXT NOT NULL,
    severity VARCHAR(20) NOT NULL,
    reference_type VARCHAR(40) NULL,
    reference_id BIGINT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_notif_family FOREIGN KEY (family_id) REFERENCES families (id) ON DELETE CASCADE,
    CONSTRAINT fk_notif_recipient FOREIGN KEY (recipient_user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_notif_recipient_read (recipient_user_id, is_read),
    INDEX idx_notif_family_created (family_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. CARE JOURNAL
CREATE TABLE IF NOT EXISTS care_journal (
    id BIGINT NOT NULL AUTO_INCREMENT,
    family_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    author_user_id BIGINT NOT NULL,
    entry_type VARCHAR(30) NOT NULL,
    title VARCHAR(180) NULL,
    content TEXT NOT NULL,
    entry_date DATE NOT NULL,
    related_task_id BIGINT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_cj_family FOREIGN KEY (family_id) REFERENCES families (id) ON DELETE CASCADE,
    CONSTRAINT fk_cj_patient FOREIGN KEY (patient_id) REFERENCES patients (id) ON DELETE CASCADE,
    CONSTRAINT fk_cj_author FOREIGN KEY (author_user_id) REFERENCES users (id),
    CONSTRAINT fk_cj_task FOREIGN KEY (related_task_id) REFERENCES care_tasks (id) ON DELETE SET NULL,
    INDEX idx_cj_family_date (family_id, entry_date),
    INDEX idx_cj_patient (patient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. TASK HISTORY (Audit Trail)
CREATE TABLE IF NOT EXISTS task_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    family_id BIGINT NOT NULL,
    task_id BIGINT NOT NULL,
    actor_user_id BIGINT NULL,
    action VARCHAR(50) NOT NULL,
    previous_status VARCHAR(30) NULL,
    new_status VARCHAR(30) NULL,
    notes TEXT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_th_family FOREIGN KEY (family_id) REFERENCES families (id) ON DELETE CASCADE,
    CONSTRAINT fk_th_task FOREIGN KEY (task_id) REFERENCES care_tasks (id) ON DELETE CASCADE,
    CONSTRAINT fk_th_actor FOREIGN KEY (actor_user_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_th_family_task (family_id, task_id),
    INDEX idx_th_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. ESCALATION LOGS
CREATE TABLE IF NOT EXISTS escalation_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    family_id BIGINT NOT NULL,
    source_type VARCHAR(30) NOT NULL,
    care_task_id BIGINT NULL,
    patient_request_id BIGINT NULL,
    escalation_level INT NOT NULL DEFAULT 1,
    reason VARCHAR(255) NOT NULL,
    notified_user_ids VARCHAR(255) NULL,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    resolved_by_id BIGINT NULL,
    resolved_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_esc_family FOREIGN KEY (family_id) REFERENCES families (id) ON DELETE CASCADE,
    CONSTRAINT fk_esc_task FOREIGN KEY (care_task_id) REFERENCES care_tasks (id) ON DELETE CASCADE,
    CONSTRAINT fk_esc_request FOREIGN KEY (patient_request_id) REFERENCES patient_requests (id) ON DELETE CASCADE,
    CONSTRAINT fk_esc_resolved_by FOREIGN KEY (resolved_by_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_esc_family_resolved (family_id, resolved),
    INDEX idx_esc_task (care_task_id),
    INDEX idx_esc_request (patient_request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. FAMILY INVITATIONS
CREATE TABLE IF NOT EXISTS family_invitations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    family_id BIGINT NOT NULL,
    invited_email VARCHAR(160) NOT NULL,
    invited_role VARCHAR(30) NOT NULL,
    relationship_label VARCHAR(80) NULL,
    invite_token VARCHAR(64) NOT NULL,
    invited_by_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_fi_token UNIQUE (invite_token),
    CONSTRAINT fk_fi_family FOREIGN KEY (family_id) REFERENCES families (id) ON DELETE CASCADE,
    CONSTRAINT fk_fi_invited_by FOREIGN KEY (invited_by_id) REFERENCES users (id),
    INDEX idx_fi_family (family_id),
    INDEX idx_fi_email (invited_email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

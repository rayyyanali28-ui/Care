-- ============================================================================
-- CareWeave - Sample Development Data (MySQL 8 / MySQL Workbench)
-- Demo Password for all accounts: CareWeave@2026
-- (BCrypt hash generated with cost factor 10)
-- ============================================================================

USE careweave;

INSERT IGNORE INTO users (id, full_name, email, password_hash, phone_number, role, active) VALUES
(1, 'Ananya Kulkarni', 'ananya@careweave.demo', '$2a$10$fM2CKt9u05HlO4h/cuxlfugIGpYHvxIWOCVeEKOGtHRZIi0rAclG6', '+91 98201 11001', 'FAMILY_ADMIN', TRUE),
(2, 'Rohan Kulkarni', 'rohan@careweave.demo', '$2a$10$fM2CKt9u05HlO4h/cuxlfugIGpYHvxIWOCVeEKOGtHRZIi0rAclG6', '+91 98201 11002', 'FAMILY_MEMBER', TRUE),
(3, 'Meera Kulkarni', 'meera@careweave.demo', '$2a$10$fM2CKt9u05HlO4h/cuxlfugIGpYHvxIWOCVeEKOGtHRZIi0rAclG6', '+91 98201 11003', 'FAMILY_MEMBER', TRUE),
(4, 'Rajesh Kulkarni', 'rajesh@careweave.demo', '$2a$10$fM2CKt9u05HlO4h/cuxlfugIGpYHvxIWOCVeEKOGtHRZIi0rAclG6', '+91 98201 11004', 'PATIENT', TRUE),
(5, 'Vikram Deshmukh', 'vikram@careweave.demo', '$2a$10$fM2CKt9u05HlO4h/cuxlfugIGpYHvxIWOCVeEKOGtHRZIi0rAclG6', '+91 98209 22001', 'FAMILY_ADMIN', TRUE);

INSERT IGNORE INTO families (id, family_name, invite_code, care_summary, reminder_minutes_before, overdue_grace_minutes, request_escalation_minutes, created_by_user_id) VALUES
(1, 'Kulkarni Family Care', 'CW-CARE-2026', 'Post-operative recovery coordination following right knee replacement surgery.', 15, 15, 10, 1),
(2, 'Deshmukh Family Care', 'CW-DESH-2026', 'Post-cardiac recovery monitoring workspace.', 15, 15, 10, 5);

INSERT IGNORE INTO family_members (id, family_id, user_id, member_role, relationship_label, is_primary_contact, active) VALUES
(1, 1, 1, 'FAMILY_ADMIN', 'Daughter (Primary Coordinator)', TRUE, TRUE),
(2, 1, 2, 'FAMILY_MEMBER', 'Son', FALSE, TRUE),
(3, 1, 3, 'FAMILY_MEMBER', 'Spouse', TRUE, TRUE),
(4, 1, 4, 'PATIENT', 'Patient', FALSE, TRUE),
(5, 2, 5, 'FAMILY_ADMIN', 'Primary Caregiver', TRUE, TRUE);

INSERT IGNORE INTO patients (id, family_id, user_id, full_name, age, gender, blood_group, discharge_date, hospital_name, primary_condition, care_instructions, allergies, mobility_notes, emergency_contact_name, emergency_contact_phone, doctor_name, doctor_phone) VALUES
(1, 1, 4, 'Rajesh Kulkarni', 68, 'Male', 'O+', DATE_SUB(CURDATE(), INTERVAL 4 DAY), 'Sahyadri Specialty Hospital', 'Post Total Knee Replacement Recovery', '1. Keep surgical dressing dry and clean.\n2. Walk 10 minutes with walker after afternoon physiotherapy.\n3. Ensure 2L hydration daily.', 'Penicillin, Sulfa drugs', 'Uses front-wheeled walker; requires supervision on stairs.', 'Ananya Kulkarni', '+91 98201 11001', 'Dr. Arvind Deshpande', '+91 20 6721 4400'),
(2, 2, NULL, 'Suhasini Deshmukh', 72, 'Female', 'B+', DATE_SUB(CURDATE(), INTERVAL 2 DAY), 'Deenanath Mangeshkar Hospital', 'Post-Angioplasty Rest & Monitoring', 'Monitor blood pressure morning and evening.', 'None known', 'Short indoor walks only.', 'Vikram Deshmukh', '+91 98209 22001', 'Dr. Sneha Joshi', '+91 20 4015 1000');

INSERT IGNORE INTO availability (id, family_id, user_id, status, status_note) VALUES
(1, 1, 1, 'AVAILABLE', 'Working from home today — available for meds & doctor calls'),
(2, 1, 2, 'AVAILABLE', 'At home until 6:00 PM'),
(3, 1, 3, 'BUSY', 'Preparing lunch & pharmacy run'),
(4, 2, 5, 'AVAILABLE', 'Active coordinator');

INSERT IGNORE INTO care_tasks (id, family_id, patient_id, title, description, category, priority, critical_task, scheduled_date, scheduled_time, assigned_caregiver_id, created_by_id, status, reminder_sent, overdue_notified, escalated, caregiver_confirmed, patient_confirmed) VALUES
(1, 1, 1, 'Morning Pain Relief & Blood Thinner', 'Administer prescribed morning dose with warm water after breakfast.', 'MEDICATION', 'CRITICAL', TRUE, CURDATE(), '08:30:00', 1, 1, 'COMPLETED', TRUE, FALSE, FALSE, TRUE, TRUE),
(2, 1, 1, 'Balanced Lunch & Hydration Check', 'Low-sodium dal khichdi, steamed vegetables, and 250ml water.', 'MEALS_FEEDING', 'MEDIUM', FALSE, CURDATE(), '12:30:00', 3, 1, 'COMPLETED', TRUE, FALSE, FALSE, TRUE, FALSE),
(3, 1, 1, 'Knee Dressing Inspection & Ice Pack', 'Inspect surgical bandage and apply wrapped cold pack for 15 minutes.', 'WOUND_CARE', 'HIGH', TRUE, CURDATE(), '15:30:00', 2, 1, 'ASSIGNED', FALSE, FALSE, FALSE, FALSE, FALSE),
(4, 1, 1, 'Evening Blood Pressure & SpO2 Check', 'Record systolic/diastolic BP, pulse rate, and oxygen saturation.', 'VITAL_SIGNS', 'HIGH', TRUE, CURDATE(), '18:30:00', NULL, 1, 'UNCLAIMED', FALSE, FALSE, FALSE, FALSE, FALSE),
(5, 1, 1, 'Guided Knee Flexion Exercises', '10 gentle heel slides and ankle pumps as instructed by physiotherapist.', 'PHYSICAL_THERAPY', 'MEDIUM', FALSE, CURDATE(), '17:00:00', NULL, 1, 'UNCLAIMED', FALSE, FALSE, FALSE, FALSE, FALSE);

INSERT IGNORE INTO care_journal (id, family_id, patient_id, author_user_id, entry_type, title, content, entry_date, related_task_id) VALUES
(1, 1, 1, 1, 'TASK_COMPLETION', 'Morning medication completed', 'Medication task completed by Ananya. Pain level reported 3/10.', CURDATE(), 1),
(2, 1, 1, 3, 'MEAL', 'Patient completed lunch', 'Patient completed lunch with good appetite and drank a full glass of water.', CURDATE(), 2),
(3, 1, 1, 2, 'OBSERVATION', 'Morning mobility check', 'Walked across the living room using walker with steady balance.', CURDATE(), NULL);

INSERT IGNORE INTO patient_requests (id, family_id, patient_id, requested_by_user_id, category, priority, details, status, routed_caregiver_id) VALUES
(1, 1, 1, 4, 'WATER', 'NORMAL', 'Could someone bring a warm glass of water?', 'ROUTED', 1);

INSERT IGNORE INTO notifications (id, family_id, recipient_user_id, type, title, message, severity, reference_type, reference_id, is_read) VALUES
(1, 1, 1, 'PATIENT_HELP_REQUEST', 'Patient Help Request: Water', 'Rajesh Kulkarni requested Water. Routed to you as an available caregiver.', 'INFO', 'PATIENT_REQUEST', 1, FALSE),
(2, 1, 2, 'TASK_ASSIGNED', 'Assigned Care Task: Knee Dressing Inspection & Ice Pack', 'Scheduled today. Please confirm completion once finished.', 'INFO', 'CARE_TASK', 3, FALSE);

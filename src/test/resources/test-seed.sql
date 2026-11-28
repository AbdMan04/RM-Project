-- Minimal data for the database tests (password of every user: Password@123)
INSERT INTO system_settings (setting_key, setting_value) VALUES
('system_name', 'Test'), ('university_email_domain', 'university.edu'), ('max_reservation_hours', '4'),
('max_advance_booking_days', '60'), ('max_pending_requests_per_user', '5'), ('session_timeout_minutes', '30');

INSERT INTO faculties (id, name) VALUES (1, 'Faculty of IT');
INSERT INTO departments (id, faculty_id, name) VALUES (1, 1, 'Software Engineering'), (2, 1, 'Computer Science');

INSERT INTO users (id, full_name, email, password_hash, university_id, department_id, role, status) VALUES
(1, 'Sys Admin',   'admin@university.edu',    '$2a$10$.MRXuCz9HLoXJvsZkJjvAehhwcVazjhoR8RXE4ehsBd/rdy/7fdwK', 'A0001', 1, 'SYSTEM_ADMIN', 'ACTIVE'),
(2, 'Lab Admin',   'lab@university.edu',      '$2a$10$.MRXuCz9HLoXJvsZkJjvAehhwcVazjhoR8RXE4ehsBd/rdy/7fdwK', 'L0001', 1, 'LAB_ADMIN',    'ACTIVE'),
(3, 'Dr Faculty',  'faculty@university.edu',  '$2a$10$.MRXuCz9HLoXJvsZkJjvAehhwcVazjhoR8RXE4ehsBd/rdy/7fdwK', 'F0001', 1, 'FACULTY',      'ACTIVE'),
(4, 'Student One', 'student1@university.edu', '$2a$10$.MRXuCz9HLoXJvsZkJjvAehhwcVazjhoR8RXE4ehsBd/rdy/7fdwK', 'S0001', 1, 'STUDENT',      'ACTIVE'),
(5, 'Student Two', 'student2@university.edu', '$2a$10$.MRXuCz9HLoXJvsZkJjvAehhwcVazjhoR8RXE4ehsBd/rdy/7fdwK', 'S0002', 2, 'STUDENT',      'ACTIVE'),
(6, 'Blocked One', 'blocked@university.edu',  '$2a$10$.MRXuCz9HLoXJvsZkJjvAehhwcVazjhoR8RXE4ehsBd/rdy/7fdwK', 'S0003', 1, 'STUDENT',      'BLOCKED');

INSERT INTO resources (id, name, resource_type, department_id, location, capacity, status, open_time, close_time, access_level, own_department_only) VALUES
(1, 'Open Lab',          'LABORATORY',           1, 'Building A, Room 1', 30, 'AVAILABLE', '08:00', '18:00', 'ALL_USERS',    FALSE),
(2, 'Research GPU',      'COMPUTER_WORKSTATION', 1, 'Building A, Room 2', 1,  'AVAILABLE', '08:00', '18:00', 'FACULTY_ONLY', FALSE),
(3, 'Mass Spectrometer', 'SCIENTIFIC_EQUIPMENT', 1, 'Building A, Room 3', NULL,'AVAILABLE', '08:00', '18:00', 'ALL_USERS',    FALSE),
(4, 'CS Meeting Room',   'MEETING_ROOM',         2, 'Building B, Room 4', 10, 'AVAILABLE', '08:00', '18:00', 'ALL_USERS',    TRUE),
(5, 'Closed Lab',        'LABORATORY',           1, 'Building A, Room 5', 20, 'INACTIVE',  '08:00', '18:00', 'ALL_USERS',    FALSE);

INSERT INTO laboratories (resource_id, lab_number, supervisor, available_workstations, supported_activities) VALUES
(1, 'A-1', 'Eng. Supervisor', 30, 'Programming'), (5, 'A-5', 'Eng. Supervisor', 20, 'None');
INSERT INTO computer_workstations (resource_id, specifications, installed_software, operating_system) VALUES
(2, 'RTX 4090, 128 GB RAM', 'PyTorch, CUDA', 'Ubuntu 24.04');
INSERT INTO scientific_equipment (resource_id, equipment_model, serial_number, usage_instructions, required_training, authorization_required) VALUES
(3, 'MS-9000', 'SER-0003', 'Handle with care', 'Mass spectrometry course', TRUE);
INSERT INTO meeting_rooms (resource_id, room_number, seating_capacity, facilities) VALUES (4, 'B-4', 10, 'Projector');

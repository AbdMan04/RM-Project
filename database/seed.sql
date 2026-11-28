-- =====================================================================
--  Sample data for demos.  Run AFTER schema.sql:
--      mysql -u root -p rms_db < database/seed.sql
--
--  Every account below uses the password:  Password@123
--  Reservation dates are relative to the day you run this script.
-- =====================================================================

-- ---------------------------------------------------------------- settings
INSERT INTO system_settings (setting_key, setting_value, description) VALUES
('system_name',                   'UniReserve',     'Name shown in the navigation bar'),
('university_email_domain',       'university.edu', 'Only e-mails ending with @<domain> may register (leave empty to allow any domain)'),
('max_reservation_hours',         '4',              'Maximum length of one reservation, in hours'),
('max_advance_booking_days',      '60',             'How many days ahead a resource can be reserved'),
('max_pending_requests_per_user', '5',              'Maximum number of pending requests a user can have at once'),
('session_timeout_minutes',       '30',             'Inactive sessions expire after this many minutes');

-- ------------------------------------------------- faculties & departments
INSERT INTO faculties (id, name) VALUES
(1, 'Faculty of Engineering'),
(2, 'Faculty of Science'),
(3, 'Faculty of Information Technology');

INSERT INTO departments (id, faculty_id, name) VALUES
(1, 1, 'Electrical Engineering'),
(2, 1, 'Mechanical Engineering'),
(3, 2, 'Chemistry'),
(4, 2, 'Physics'),
(5, 2, 'Biology'),
(6, 3, 'Software Engineering'),
(7, 3, 'Computer Science'),
(8, 3, 'Information Systems');

INSERT INTO resource_categories (id, name, description) VALUES
(1, 'Computing',             'Computer labs, workstations and servers'),
(2, 'Electronics',           'Electronics and embedded systems equipment'),
(3, 'Chemistry & Materials', 'Wet labs and analytical instruments'),
(4, 'Physics Instruments',   'Physics laboratories and measurement devices'),
(5, 'Teaching Spaces',       'Spaces mainly used for lectures and tutorials'),
(6, 'Collaboration',         'Meeting and seminar rooms');

-- ------------------------------------------------------------------- users
-- password for all accounts: Password@123  (BCrypt, cost 10)
INSERT INTO users (id, full_name, email, password_hash, university_id, department_id, role, status) VALUES
(1, 'System Administrator', 'admin@university.edu',          '$2a$10$.MRXuCz9HLoXJvsZkJjvAehhwcVazjhoR8RXE4ehsBd/rdy/7fdwK', 'A0001',    8, 'SYSTEM_ADMIN', 'ACTIVE'),
(2, 'Lina Haddad',          'labadmin.se@university.edu',    '$2a$10$.MRXuCz9HLoXJvsZkJjvAehhwcVazjhoR8RXE4ehsBd/rdy/7fdwK', 'L1001',    6, 'LAB_ADMIN',    'ACTIVE'),
(3, 'Karim Nasser',         'labadmin.chem@university.edu',  '$2a$10$.MRXuCz9HLoXJvsZkJjvAehhwcVazjhoR8RXE4ehsBd/rdy/7fdwK', 'L1002',    3, 'LAB_ADMIN',    'ACTIVE'),
(4, 'Dr. Rana Saleh',       'rana.saleh@university.edu',     '$2a$10$.MRXuCz9HLoXJvsZkJjvAehhwcVazjhoR8RXE4ehsBd/rdy/7fdwK', 'F2001',    6, 'FACULTY',      'ACTIVE'),
(5, 'Dr. Samir Odeh',       'samir.odeh@university.edu',     '$2a$10$.MRXuCz9HLoXJvsZkJjvAehhwcVazjhoR8RXE4ehsBd/rdy/7fdwK', 'F2002',    3, 'FACULTY',      'ACTIVE'),
(6, 'Omar Khalil',          'omar.khalil@university.edu',    '$2a$10$.MRXuCz9HLoXJvsZkJjvAehhwcVazjhoR8RXE4ehsBd/rdy/7fdwK', '20210001', 6, 'STUDENT',      'ACTIVE'),
(7, 'Maya Yousef',          'maya.yousef@university.edu',    '$2a$10$.MRXuCz9HLoXJvsZkJjvAehhwcVazjhoR8RXE4ehsBd/rdy/7fdwK', '20210002', 6, 'STUDENT',      'ACTIVE'),
(8, 'Yazan Amin',           'yazan.amin@university.edu',     '$2a$10$.MRXuCz9HLoXJvsZkJjvAehhwcVazjhoR8RXE4ehsBd/rdy/7fdwK', '20210003', 3, 'STUDENT',      'ACTIVE'),
(9, 'Hala Fares',           'hala.fares@university.edu',     '$2a$10$.MRXuCz9HLoXJvsZkJjvAehhwcVazjhoR8RXE4ehsBd/rdy/7fdwK', '20210004', 7, 'STUDENT',      'BLOCKED');

-- --------------------------------------------------------------- resources
INSERT INTO resources (id, name, description, resource_type, category_id, department_id, location, capacity, status, open_time, close_time, access_level, own_department_only, created_by) VALUES
(1,  'Software Engineering Lab 1', 'General-purpose programming lab used for coursework and team projects.', 'LABORATORY', 1, 6, 'IT Building, Floor 2, Room 201', 30, 'AVAILABLE', '08:00', '18:00', 'ALL_USERS', FALSE, 2),
(2,  'Mobile Development Lab', 'Lab with Android and iOS test devices. Reserved for Software Engineering students.', 'LABORATORY', 1, 6, 'IT Building, Floor 2, Room 205', 24, 'AVAILABLE', '08:00', '18:00', 'ALL_USERS', TRUE, 2),
(3,  'GPU Workstation GW-01', 'High-end workstation for machine-learning research.', 'COMPUTER_WORKSTATION', 1, 6, 'IT Building, Room 210 (Research Corner)', 1, 'AVAILABLE', '08:00', '20:00', 'FACULTY_ONLY', FALSE, 2),
(4,  'Development Workstation DW-12', 'Developer PC with dual monitors.', 'COMPUTER_WORKSTATION', 1, 6, 'IT Building, Room 201, Seat 12', 1, 'AVAILABLE', '08:00', '18:00', 'ALL_USERS', FALSE, 2),
(5,  'IT Meeting Room M1', 'Small meeting room for project teams.', 'MEETING_ROOM', 6, 6, 'IT Building, Floor 1, Room 105', 12, 'AVAILABLE', '08:00', '17:00', 'ALL_USERS', FALSE, 2),
(6,  'Organic Chemistry Lab', 'Wet lab with fume hoods for organic synthesis experiments.', 'LABORATORY', 3, 3, 'Science Building, Floor 3, Room 310', 20, 'AVAILABLE', '07:30', '16:00', 'ALL_USERS', FALSE, 3),
(7,  'Gas Chromatograph GC-2030', 'Gas chromatograph for separating and analysing volatile compounds.', 'SCIENTIFIC_EQUIPMENT', 3, 3, 'Science Building, Room 315 (Instrument Room)', NULL, 'AVAILABLE', '09:00', '15:00', 'ALL_USERS', FALSE, 3),
(8,  'UV-Vis Spectrophotometer', 'Measures absorbance of samples in the UV and visible range.', 'SCIENTIFIC_EQUIPMENT', 3, 3, 'Science Building, Room 315 (Instrument Room)', NULL, 'AVAILABLE', '08:00', '16:00', 'ALL_USERS', FALSE, 3),
(9,  'Science Seminar Room', 'Seminar room for lectures, defenses and workshops.', 'MEETING_ROOM', 6, 3, 'Science Building, Floor 1, Room 120', 40, 'AVAILABLE', '08:00', '18:00', 'ALL_USERS', FALSE, 3),
(10, 'Digital Oscilloscope DSO-4', '4-channel 200 MHz oscilloscope.', 'SCIENTIFIC_EQUIPMENT', 2, 1, 'Engineering Building, Room E-114', NULL, 'AVAILABLE', '08:00', '17:00', 'ALL_USERS', FALSE, 1),
(11, 'Old Physics Demo Lab', 'Closed lab, kept for history.', 'LABORATORY', 4, 4, 'Science Building, Basement B-02', 15, 'INACTIVE', '08:00', '16:00', 'ALL_USERS', FALSE, 1),
(12, 'Embedded Systems Lab', 'Microcontroller and PCB prototyping lab. Temporarily closed for renovation.', 'LABORATORY', 2, 1, 'Engineering Building, Floor 1, Room E-120', 16, 'UNAVAILABLE', '08:00', '17:00', 'ALL_USERS', FALSE, 1);

INSERT INTO laboratories (resource_id, lab_number, supervisor, available_workstations, supported_activities) VALUES
(1,  'IT-201',  'Eng. Lina Haddad',  30, 'Programming labs, software testing workshops, group projects'),
(2,  'IT-205',  'Eng. Lina Haddad',  24, 'Android and iOS development, UI/UX usability testing'),
(6,  'SCI-310', 'Dr. Samir Odeh',    10, 'Organic synthesis, titration, distillation'),
(11, 'SCI-B02', 'Dr. Nour Hamdan',    8, 'Mechanics demonstrations'),
(12, 'E-120',   'Eng. Tariq Mansour', 16, 'Microcontrollers, PCB prototyping, soldering');

INSERT INTO computer_workstations (resource_id, specifications, installed_software, operating_system) VALUES
(3, 'AMD Ryzen 9 7950X, 128 GB RAM, NVIDIA RTX 4090 24 GB GPU, 2 TB NVMe SSD', 'Python 3.12, PyTorch, TensorFlow, CUDA 12, MATLAB', 'Ubuntu 24.04 LTS'),
(4, 'Intel Core i7-13700, 32 GB RAM, 1 TB SSD, dual 27-inch monitors', 'IntelliJ IDEA, VS Code, NetBeans, MySQL Workbench, Docker', 'Windows 11 Pro');

INSERT INTO scientific_equipment (resource_id, equipment_model, serial_number, usage_instructions, required_training, authorization_required) VALUES
(7,  'GC-2030 Nexis', 'GC2030-0047', 'Warm up for 30 minutes. Use only approved columns. Record every run in the instrument logbook.', 'Gas chromatography safety and operation course (CHEM-LAB-201)', TRUE),
(8,  'UV-1900i', 'UV1900-1188', 'Use quartz cuvettes for the UV range. Clean the sample holder after use.', 'Basic lab safety induction', FALSE),
(10, 'DSOX1204G', 'DSO4-55012', 'Do not exceed probe voltage ratings. Return probes to the rack after use.', 'Electronics lab safety induction', FALSE);

INSERT INTO meeting_rooms (resource_id, room_number, seating_capacity, facilities) VALUES
(5, 'M-105', 12, '65-inch smart TV, whiteboard, video-conferencing camera, HDMI'),
(9, 'S-120', 40, 'Projector, microphone system, lecture podium');

-- Yazan (Chemistry student) completed the GC training
INSERT INTO resource_authorizations (user_id, resource_id, granted_by) VALUES (8, 7, 3);

-- ------------------------------------------------------------- maintenance
INSERT INTO maintenance_schedules (id, resource_id, start_datetime, end_datetime, description, status, scheduled_by) VALUES
(1, 4, TIMESTAMP(CURDATE() + INTERVAL 7 DAY, '08:00:00'),  TIMESTAMP(CURDATE() + INTERVAL 7 DAY, '18:00:00'),  'Annual hardware check and operating-system updates', 'SCHEDULED', 2),
(2, 8, TIMESTAMP(CURDATE() - INTERVAL 10 DAY, '09:00:00'), TIMESTAMP(CURDATE() - INTERVAL 10 DAY, '12:00:00'), 'Lamp replacement', 'COMPLETED', 3);

-- ------------------------------------------------------------ reservations
INSERT INTO reservations (id, resource_id, user_id, reservation_date, start_time, end_time, purpose, notes, status, status_reason) VALUES
(1,  1, 6, CURDATE() + INTERVAL 2 DAY, '10:00', '12:00', 'STUDY',    'SE432 project work',           'APPROVED',  NULL),
(2,  5, 7, CURDATE() + INTERVAL 1 DAY, '13:00', '14:00', 'MEETING',  'Team meeting for graduation project', 'PENDING', NULL),
(3,  3, 4, CURDATE() + INTERVAL 3 DAY, '09:00', '13:00', 'RESEARCH', 'Model training run',           'PENDING',   NULL),
(4,  1, 4, CURDATE() + INTERVAL 5 DAY, '08:00', '10:00', 'TEACHING', 'Lab session for SE301',        'APPROVED',  NULL),
(5,  6, 8, CURDATE() + INTERVAL 2 DAY, '09:00', '11:00', 'STUDY',    'Synthesis experiment',         'PENDING',   NULL),
(6,  4, 6, CURDATE() - INTERVAL 3 DAY, '10:00', '12:00', 'STUDY',    NULL,                           'COMPLETED', NULL),
(7,  1, 7, CURDATE() - INTERVAL 5 DAY, '14:00', '16:00', 'STUDY',    NULL,                           'COMPLETED', NULL),
(8,  5, 6, CURDATE() - INTERVAL 2 DAY, '11:00', '12:00', 'MEETING',  NULL,                           'REJECTED',  'Room reserved for the department council meeting.'),
(9,  9, 5, CURDATE() - INTERVAL 1 DAY, '10:00', '12:00', 'TEACHING', 'CHEM210 seminar',              'COMPLETED', NULL),
(10, 1, 6, CURDATE() + INTERVAL 4 DAY, '14:00', '15:00', 'STUDY',    NULL,                           'CANCELLED', 'Cancelled by the user.'),
(11, 8, 5, CURDATE() + INTERVAL 1 DAY, '09:00', '10:30', 'RESEARCH', 'Absorbance measurements',      'APPROVED',  NULL),
(12, 7, 8, CURDATE() + INTERVAL 6 DAY, '10:00', '12:00', 'RESEARCH', 'Sample analysis for thesis',   'PENDING',   NULL);

INSERT INTO reservation_history (reservation_id, old_status, new_status, changed_by, reason) VALUES
(1,  NULL,       'PENDING',   6, 'Reservation requested'),
(1,  'PENDING',  'APPROVED',  2, NULL),
(2,  NULL,       'PENDING',   7, 'Reservation requested'),
(3,  NULL,       'PENDING',   4, 'Reservation requested'),
(4,  NULL,       'PENDING',   4, 'Reservation requested'),
(4,  'PENDING',  'APPROVED',  2, NULL),
(5,  NULL,       'PENDING',   8, 'Reservation requested'),
(6,  NULL,       'PENDING',   6, 'Reservation requested'),
(6,  'PENDING',  'APPROVED',  2, NULL),
(6,  'APPROVED', 'COMPLETED', 2, NULL),
(7,  NULL,       'PENDING',   7, 'Reservation requested'),
(7,  'PENDING',  'APPROVED',  2, NULL),
(7,  'APPROVED', 'COMPLETED', NULL, 'Automatically completed after the end time'),
(8,  NULL,       'PENDING',   6, 'Reservation requested'),
(8,  'PENDING',  'REJECTED',  2, 'Room reserved for the department council meeting.'),
(9,  NULL,       'PENDING',   5, 'Reservation requested'),
(9,  'PENDING',  'APPROVED',  3, NULL),
(9,  'APPROVED', 'COMPLETED', 3, NULL),
(10, NULL,       'PENDING',   6, 'Reservation requested'),
(10, 'PENDING',  'APPROVED',  2, NULL),
(10, 'APPROVED', 'CANCELLED', 6, 'Cancelled by the user.'),
(11, NULL,       'PENDING',   5, 'Reservation requested'),
(11, 'PENDING',  'APPROVED',  3, NULL),
(12, NULL,       'PENDING',   8, 'Reservation requested');

-- =====================================================================
--  One-time setup: creates the databases and the application account.
--  Run as MySQL root:   mysql -u root -p < database/setup.sql
--
--  Change the password below, and put the same password in
--  src/main/resources/app.properties (db.password).
-- =====================================================================

CREATE DATABASE IF NOT EXISTS rms_db   CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS rms_test CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;  -- used by the automated tests

CREATE USER IF NOT EXISTS 'rms_app'@'localhost' IDENTIFIED BY 'Rms_App#2026';
GRANT SELECT, INSERT, UPDATE, DELETE ON rms_db.* TO 'rms_app'@'localhost';
-- the tests rebuild their own schema, so they need DDL rights on rms_test only
GRANT ALL PRIVILEGES ON rms_test.* TO 'rms_app'@'localhost';
FLUSH PRIVILEGES;

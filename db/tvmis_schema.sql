-- ============================================================================
-- TRAFFIC VIOLATION MANAGEMENT INFORMATION SYSTEM (TVMIS)
-- Database: lto_system
-- Design: Third Normal Form (3NF), InnoDB
-- Exclusive to LTO Region XI – Davao Region
-- ============================================================================

CREATE DATABASE IF NOT EXISTS lto_system
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE lto_system;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS fine_schedule_history;
DROP TABLE IF EXISTS violation_fines;
DROP TABLE IF EXISTS settlement_verifications;
DROP TABLE IF EXISTS top_records;
DROP TABLE IF EXISTS top_violations;
DROP TABLE IF EXISTS top_permits;
DROP TABLE IF EXISTS activity_logs;
DROP TABLE IF EXISTS archives;
DROP TABLE IF EXISTS violations;
DROP TABLE IF EXISTS violation_types;
DROP TABLE IF EXISTS vehicles;
DROP TABLE IF EXISTS violators;
DROP TABLE IF EXISTS region_xi_legacy;
DROP TABLE IF EXISTS user_accounts;
DROP TABLE IF EXISTS employees;
DROP TABLE IF EXISTS lto_offices;
DROP TABLE IF EXISTS regions;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS personnel;
DROP TABLE IF EXISTS roles;

-- ----------------------------------------------------------------------------
-- 1. roles
-- ----------------------------------------------------------------------------
CREATE TABLE roles (
    role_id         INT AUTO_INCREMENT PRIMARY KEY,
    role_name       VARCHAR(50)  NOT NULL UNIQUE,
    description     VARCHAR(255),
    created_at      DATETIME     DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 2. personnel
-- ----------------------------------------------------------------------------
CREATE TABLE personnel (
    personnel_id       INT AUTO_INCREMENT PRIMARY KEY,
    full_name          VARCHAR(100) NOT NULL,
    employee_id        VARCHAR(30)  UNIQUE,
    email              VARCHAR(100),
    contact_number     VARCHAR(20),
    office_branch      VARCHAR(100),
    address            VARCHAR(255),
    province           VARCHAR(100) NULL,
    city_municipality  VARCHAR(100) NULL,
    barangay           VARCHAR(100) NULL,
    zip_code           VARCHAR(10)  NULL,
    position           VARCHAR(100),
    created_at         DATETIME     DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_personnel_position CHECK (
        position IS NULL OR position IN ('Administrator', 'LTO Field Officer', 'LTO Traffic Enforcer'))
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3. users  (1-to-1 with personnel; authentication + role)
-- ----------------------------------------------------------------------------
CREATE TABLE users (
    user_id         INT AUTO_INCREMENT PRIMARY KEY,
    personnel_id    INT          NOT NULL UNIQUE,
    username        VARCHAR(50)  NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    role_id         INT          NOT NULL,
    is_active       TINYINT(1)   DEFAULT 1,
    created_at      DATETIME     DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_personnel FOREIGN KEY (personnel_id)
        REFERENCES personnel(personnel_id) ON DELETE CASCADE,
    CONSTRAINT fk_users_role FOREIGN KEY (role_id)
        REFERENCES roles(role_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3a. regions  (TVMIS is exclusive to Region XI – Davao Region)
-- ----------------------------------------------------------------------------
CREATE TABLE regions (
    region_id       INT AUTO_INCREMENT PRIMARY KEY,
    region_code     VARCHAR(10)  NOT NULL UNIQUE,
    region_name     VARCHAR(100) NOT NULL UNIQUE,
    is_active       TINYINT(1)   NOT NULL DEFAULT 1,
    created_at      DATETIME     DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3b. lto_offices  (Region XI offices; province/city come from this table)
-- ----------------------------------------------------------------------------
CREATE TABLE lto_offices (
    office_id         INT AUTO_INCREMENT PRIMARY KEY,
    region_id         INT          NOT NULL,
    office_name       VARCHAR(100) NOT NULL UNIQUE,
    office_code       VARCHAR(20)  NULL,
    district          VARCHAR(100) NULL,
    office_address    VARCHAR(255) NULL,
    province          VARCHAR(100) NOT NULL,
    city_municipality VARCHAR(100) NOT NULL,
    is_active         TINYINT(1)   NOT NULL DEFAULT 1,
    is_authorized     TINYINT(1)   NOT NULL DEFAULT 0,
    created_at        DATETIME     DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_lto_offices_region FOREIGN KEY (region_id)
        REFERENCES regions(region_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3c. employees  (personnel details + office + approval status)
-- ----------------------------------------------------------------------------
CREATE TABLE employees (
    employee_id       INT AUTO_INCREMENT PRIMARY KEY,
    personnel_id      INT          NULL UNIQUE,
    employee_number   VARCHAR(30)  NOT NULL UNIQUE,
    full_name         VARCHAR(100) NOT NULL,
    position          VARCHAR(100) NOT NULL,
    office_id         INT          NOT NULL,
    email             VARCHAR(100) NOT NULL UNIQUE,
    contact_number    VARCHAR(20)  NOT NULL,
    approval_status   ENUM('PENDING','APPROVED','REJECTED','SUSPENDED') NOT NULL DEFAULT 'PENDING',
    approved_at       DATETIME     NULL,
    approved_by       INT          NULL,
    suspended_at      DATETIME     NULL,
    suspended_by      INT          NULL,
    created_at        DATETIME     DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_employees_personnel FOREIGN KEY (personnel_id)
        REFERENCES personnel(personnel_id) ON DELETE SET NULL,
    CONSTRAINT fk_employees_office FOREIGN KEY (office_id)
        REFERENCES lto_offices(office_id),
    CONSTRAINT fk_employees_suspended_by FOREIGN KEY (suspended_by)
        REFERENCES personnel(personnel_id) ON DELETE SET NULL,
    CONSTRAINT chk_employees_position CHECK (
        position IN ('Administrator', 'LTO Field Officer', 'LTO Traffic Enforcer'))
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3d. user_accounts  (credentials + administrator approval)
-- ----------------------------------------------------------------------------
CREATE TABLE user_accounts (
    account_id        INT AUTO_INCREMENT PRIMARY KEY,
    employee_id       INT          NOT NULL UNIQUE,
    user_id           INT          NULL UNIQUE,
    username          VARCHAR(50)  NOT NULL UNIQUE,
    password_hash     VARCHAR(255) NOT NULL,
    role_id           INT          NOT NULL,
    account_status    ENUM('PENDING','ACTIVE','INACTIVE','REJECTED','SUSPENDED')
                      NOT NULL DEFAULT 'PENDING',
    approved_at       DATETIME     NULL,
    approved_by       INT          NULL,
    created_at        DATETIME     DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_accounts_employee FOREIGN KEY (employee_id)
        REFERENCES employees(employee_id) ON DELETE CASCADE,
    CONSTRAINT fk_user_accounts_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE SET NULL,
    CONSTRAINT fk_user_accounts_role FOREIGN KEY (role_id)
        REFERENCES roles(role_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3e. region_xi_legacy  (accounts that predate Region XI enforcement)
-- New personnel must go through employees/user_accounts approval instead.
-- ----------------------------------------------------------------------------
CREATE TABLE region_xi_legacy (
    personnel_id    INT PRIMARY KEY,
    marked_at       DATETIME DEFAULT CURRENT_TIMESTAMP,
    note            VARCHAR(100),
    CONSTRAINT fk_region_xi_legacy_personnel FOREIGN KEY (personnel_id)
        REFERENCES personnel(personnel_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3f. login_history  (authentication attempt audit trail)
-- ----------------------------------------------------------------------------
CREATE TABLE login_history (
    login_id           INT AUTO_INCREMENT PRIMARY KEY,
    user_id            INT          NULL,
    attempted_username VARCHAR(50)  NOT NULL,
    status             VARCHAR(20)  NOT NULL,
    login_time         DATETIME     DEFAULT CURRENT_TIMESTAMP,
    logout_time        DATETIME     NULL,
    CONSTRAINT fk_login_history_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 4. violators
-- ----------------------------------------------------------------------------
CREATE TABLE violators (
    violator_id     INT AUTO_INCREMENT PRIMARY KEY,
    full_name       VARCHAR(100) NOT NULL,
    license_number  VARCHAR(30)  NOT NULL UNIQUE,
    address         VARCHAR(255),
    contact_number  VARCHAR(20),
    is_active       TINYINT(1)   DEFAULT 1,
    created_at      DATETIME     DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 5. vehicles  (many-to-one to violators; LTO Certificate of Registration fields)
-- ----------------------------------------------------------------------------
CREATE TABLE vehicles (
    vehicle_id      INT AUTO_INCREMENT PRIMARY KEY,
    violator_id     INT          NOT NULL,
    plate_number    VARCHAR(20)  NOT NULL UNIQUE,
    vehicle_type    VARCHAR(50),
    brand           VARCHAR(50),
    model           VARCHAR(50),
    color           VARCHAR(30),
    body_type       VARCHAR(50),
    year_model      VARCHAR(10),
    engine_no       VARCHAR(50),
    chassis_no      VARCHAR(50),
    mv_file_no      VARCHAR(50),
    fuel_type       VARCHAR(30),
    classification  VARCHAR(50),
    is_active       TINYINT(1)   DEFAULT 1,
    created_at      DATETIME     DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_vehicles_violator FOREIGN KEY (violator_id)
        REFERENCES violators(violator_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 6. violation_types  (fine amounts live here, never hardcoded in Java)
-- ----------------------------------------------------------------------------
CREATE TABLE violation_types (
    violation_type_id INT AUTO_INCREMENT PRIMARY KEY,
    violation_code    VARCHAR(20) NOT NULL UNIQUE,
    description       VARCHAR(255) NOT NULL,
    fine_amount       DECIMAL(10,2) NOT NULL,
    legal_reference   VARCHAR(150) NULL,
    effective_date    DATE NULL,
    is_active         TINYINT(1) DEFAULT 1,
    created_at        DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 7. violations
-- ----------------------------------------------------------------------------
CREATE TABLE violations (
    violation_id       INT AUTO_INCREMENT PRIMARY KEY,
    violator_id        INT NOT NULL,
    vehicle_id         INT,
    personnel_id       INT NOT NULL,
    violation_type_id  INT NOT NULL,
    office_id          INT NULL,
    offense_number     INT NOT NULL DEFAULT 1,
    violation_date     DATETIME NOT NULL,
    violation_location VARCHAR(255),
    description        TEXT,
    fine_amount        DECIMAL(10,2) NOT NULL,
    payment_status     ENUM('UNPAID','PAID','PARTIAL') DEFAULT 'UNPAID',
    record_status      ENUM('ACTIVE','SETTLED','ARCHIVED','CANCELLED') NOT NULL DEFAULT 'ACTIVE',
    office_branch      VARCHAR(100),
    district           VARCHAR(100),
    created_at         DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at         DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_violations_violator     FOREIGN KEY (violator_id)      REFERENCES violators(violator_id),
    CONSTRAINT fk_violations_vehicle      FOREIGN KEY (vehicle_id)       REFERENCES vehicles(vehicle_id) ON DELETE SET NULL,
    CONSTRAINT fk_violations_personnel    FOREIGN KEY (personnel_id)     REFERENCES personnel(personnel_id),
    CONSTRAINT fk_violations_violation_type FOREIGN KEY (violation_type_id) REFERENCES violation_types(violation_type_id),
    CONSTRAINT fk_violations_office       FOREIGN KEY (office_id)        REFERENCES lto_offices(office_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 8. archives  (historical preservation, administrator-managed archiving)
-- ----------------------------------------------------------------------------
CREATE TABLE archives (
    archive_id     INT AUTO_INCREMENT PRIMARY KEY,
    violation_id   INT          NOT NULL UNIQUE,
    archived_at    DATETIME     DEFAULT CURRENT_TIMESTAMP,
    archived_by    INT,
    reason         VARCHAR(255),
    archive_status ENUM('ARCHIVED','RESTORED') NOT NULL DEFAULT 'ARCHIVED',
    restored_at    DATETIME     NULL,
    restored_by    INT          NULL,
    CONSTRAINT fk_archives_violation   FOREIGN KEY (violation_id)   REFERENCES violations(violation_id),
    CONSTRAINT fk_archives_archived_by FOREIGN KEY (archived_by)    REFERENCES personnel(personnel_id),
    CONSTRAINT fk_archives_restored_by FOREIGN KEY (restored_by)    REFERENCES personnel(personnel_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 10. activity_logs
-- ----------------------------------------------------------------------------
CREATE TABLE activity_logs (
    log_id       INT AUTO_INCREMENT PRIMARY KEY,
    personnel_id INT,
    action       VARCHAR(100) NOT NULL,
    table_name   VARCHAR(50),
    record_id    INT,
    old_values   TEXT,
    new_values   TEXT,
    created_at   DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_activity_logs_personnel FOREIGN KEY (personnel_id)
        REFERENCES personnel(personnel_id) ON DELETE SET NULL
) ENGINE=InnoDB;

SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------------------------------------------------------
-- Indexes for frequently searched columns
-- ----------------------------------------------------------------------------
CREATE INDEX idx_users_username        ON users(username);
CREATE INDEX idx_users_personnel       ON users(personnel_id);
CREATE INDEX idx_violators_license     ON violators(license_number);
CREATE INDEX idx_violators_name        ON violators(full_name);
CREATE INDEX idx_vehicles_plate        ON vehicles(plate_number);
CREATE INDEX idx_vehicles_violator     ON vehicles(violator_id);
CREATE INDEX idx_violations_violator   ON violations(violator_id);
CREATE INDEX idx_violations_vehicle    ON violations(vehicle_id);
CREATE INDEX idx_violations_personnel  ON violations(personnel_id);
CREATE INDEX idx_violations_type       ON violations(violation_type_id);
CREATE INDEX idx_violations_date       ON violations(violation_date);
CREATE INDEX idx_violations_status     ON violations(payment_status);
CREATE INDEX idx_violations_rec_status ON violations(record_status);
CREATE INDEX idx_violations_office     ON violations(office_id);
CREATE INDEX idx_activity_logs_personnel ON activity_logs(personnel_id);
CREATE INDEX idx_activity_logs_date    ON activity_logs(created_at);
CREATE INDEX idx_activity_logs_action  ON activity_logs(action);
CREATE INDEX idx_personnel_full_name   ON personnel(full_name);
CREATE INDEX idx_personnel_position    ON personnel(position);
CREATE INDEX idx_employees_employee_number ON employees(employee_number);
CREATE INDEX idx_user_accounts_username ON user_accounts(username);
CREATE INDEX idx_activity_logs_created_action ON activity_logs(created_at, action);

-- ----------------------------------------------------------------------------
-- Sample reference data (violation types — LTO catalog)
-- ----------------------------------------------------------------------------
INSERT INTO violation_types (violation_code, description, fine_amount) VALUES
('LTO-01', 'Driving Without License', 3000.00),
('LTO-02', 'Reckless Driving', 2000.00),
('LTO-03', 'Helmet Violation', 1500.00),
('LTO-04', 'Unregistered Motor Vehicle', 10000.00),
('LTO-05', 'Traffic Signs Violation', 1000.00),
('LTO-06', 'Illegal Parking', 1000.00),
('LTO-07', 'Seatbelt Violation', 1000.00),
('LTO-08', 'Colorum', 6000.00),
('LTO-09', 'No OR/CR', 1000.00);

-- ----------------------------------------------------------------------------
-- Roles
-- ----------------------------------------------------------------------------
INSERT INTO roles (role_name, description) VALUES
('Administrator', 'Full access to the system'),
('LTO Field Officer', 'Register violators and vehicles; record violations; generate Digital T.O.P.s'),
('LTO Traffic Enforcer', 'Encode apprehension information; record violations; generate T.O.P.s subject to authorization'),
('LTO REGIONAL PERSONNEL', 'Access records per assigned permissions; manage assigned administrative functions');

-- ----------------------------------------------------------------------------
-- LTO Region XI – Davao Region (the only region served by TVMIS)
-- ----------------------------------------------------------------------------
INSERT INTO regions (region_code, region_name) VALUES
('XI', 'REGION XI – DAVAO REGION');

INSERT INTO lto_offices (region_id, office_name, province, city_municipality, is_authorized)
SELECT r.region_id, o.office_name, o.province, o.city_municipality, 1
FROM regions r
JOIN (
    SELECT 'LTO Davao City North'             AS office_name, 'Davao del Sur'    AS province, 'Davao City'                  AS city_municipality
    UNION ALL SELECT 'LTO Davao City South',              'Davao del Sur',    'Davao City'
    UNION ALL SELECT 'LTO Digos District Office',         'Davao del Sur',    'Digos City'
    UNION ALL SELECT 'LTO Davao de Oro District Office',  'Davao de Oro',     'Nabunturan'
    UNION ALL SELECT 'LTO Tagum District Office',         'Davao del Norte',  'Tagum City'
    UNION ALL SELECT 'LTO Panabo District Office',        'Davao del Norte',  'Panabo City'
    UNION ALL SELECT 'LTO Samal District Office',         'Davao del Norte',  'Island Garden City of Samal'
    UNION ALL SELECT 'LTO Malita District Office',        'Davao Occidental', 'Malita'
    UNION ALL SELECT 'LTO Mati District Office',          'Davao Oriental',   'Mati City'
) o
WHERE r.region_code = 'XI';

-- ----------------------------------------------------------------------------
-- Digital TOP (Temporary Operator's Permit) Tables
-- Mirrors the digital LTO Temporary Operator's Permit form design
-- ----------------------------------------------------------------------------
CREATE TABLE top_permits (
    top_permit_id         INT AUTO_INCREMENT PRIMARY KEY,
    permit_number         VARCHAR(30)  NOT NULL UNIQUE,
    last_name             VARCHAR(100) NOT NULL,
    first_name            VARCHAR(100) NOT NULL,
    middle_name           VARCHAR(100),
    address               VARCHAR(255),
    license_type          VARCHAR(50),
    license_number        VARCHAR(30),
    license_other         VARCHAR(100),
    plate_no              VARCHAR(20),
    file_no               VARCHAR(20),
    make_and_type         VARCHAR(100),
    engine_no             VARCHAR(50),
    chassis_no            VARCHAR(50),
    registered_owner      VARCHAR(100),
    owner_address         VARCHAR(255),
    place_apprehension    VARCHAR(255),
    apprehension_date     DATE,
    apprehension_time     TIME,
    confiscated_items     VARCHAR(100),
    redemption_office     VARCHAR(100),
    notes_remarks         TEXT,
    officer_name          VARCHAR(100),
    dep_id_no             VARCHAR(30),
    unit_station          VARCHAR(100),
    payment_reference     VARCHAR(30),
    payment_status        ENUM('UNPAID','PAID','PARTIAL') DEFAULT 'UNPAID',
    settlement_status     ENUM('DRAFT','ISSUED','SETTLED','ARCHIVED','CANCELLED','VOIDED') DEFAULT 'DRAFT',
    settlement_verified_at DATETIME DEFAULT NULL,
    settlement_verified_by INT DEFAULT NULL,
    created_at            DATETIME     DEFAULT CURRENT_TIMESTAMP,
    created_by            INT,
    CONSTRAINT fk_top_permits_created_by FOREIGN KEY (created_by) REFERENCES personnel(personnel_id)
) ENGINE=InnoDB;

CREATE TABLE top_violations (
    top_violation_id   INT AUTO_INCREMENT PRIMARY KEY,
    top_permit_id      INT          NOT NULL,
    violation_category VARCHAR(20),
    violation_code     VARCHAR(20),
    violation_desc     VARCHAR(255) NOT NULL,
    is_other           TINYINT(1)   DEFAULT 0,
    CONSTRAINT fk_top_violations_permit FOREIGN KEY (top_permit_id) REFERENCES top_permits(top_permit_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX idx_top_permits_number ON top_permits(permit_number);
CREATE INDEX idx_top_permits_date   ON top_permits(created_at);
CREATE INDEX idx_top_permits_payment_ref ON top_permits(payment_reference);
CREATE INDEX idx_top_permits_payment_status ON top_permits(payment_status);
CREATE INDEX idx_top_violations_permit ON top_violations(top_permit_id);

-- ----------------------------------------------------------------------------
-- TOP_Records  (Digital Temporary Operator's Permit records)
-- Connects to Violations via violation_id; stores generated T.O.P. reference
-- numbers and document metadata.
-- ----------------------------------------------------------------------------
CREATE TABLE top_records (
    top_record_id     INT AUTO_INCREMENT PRIMARY KEY,
    top_reference     VARCHAR(30)  NOT NULL UNIQUE,
    top_permit_id     INT          NULL,
    violation_id      INT          NOT NULL UNIQUE,
    violator_id       INT          NOT NULL,
    vehicle_id        INT,
    issuing_office    VARCHAR(100) NOT NULL,
    date_issued       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    generated_by      INT          NOT NULL,
    document_path     VARCHAR(255) NULL,
    top_status        ENUM('ISSUED','SETTLED','ARCHIVED','CANCELLED','VOIDED') NOT NULL DEFAULT 'ISSUED',
    sample_flag       TINYINT(1)   NOT NULL DEFAULT 1,
    created_at        DATETIME     DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_top_records_violation FOREIGN KEY (violation_id)
        REFERENCES violations(violation_id) ON DELETE CASCADE,
    CONSTRAINT fk_top_records_violator FOREIGN KEY (violator_id)
        REFERENCES violators(violator_id),
    CONSTRAINT fk_top_records_vehicle FOREIGN KEY (vehicle_id)
        REFERENCES vehicles(vehicle_id) ON DELETE SET NULL,
    CONSTRAINT fk_top_records_generated_by FOREIGN KEY (generated_by)
        REFERENCES personnel(personnel_id)
) ENGINE=InnoDB;

CREATE INDEX idx_top_records_reference ON top_records(top_reference);
CREATE INDEX idx_top_records_violation ON top_records(violation_id);

-- ----------------------------------------------------------------------------
-- violation_fines  (offense-level fine schedule: First/Second/Third or Fixed)
-- ----------------------------------------------------------------------------
CREATE TABLE violation_fines (
    fine_id             INT AUTO_INCREMENT PRIMARY KEY,
    violation_type_id   INT NOT NULL UNIQUE,
    first_offense_fine  DECIMAL(10,2) NULL,
    second_offense_fine DECIMAL(10,2) NULL,
    third_offense_fine  DECIMAL(10,2) NULL,
    fixed_fine          DECIMAL(10,2) NULL,
    legal_reference     VARCHAR(150) NULL,
    repeat_period_months INT NOT NULL DEFAULT 12,
    effective_date      DATE NOT NULL,
    is_active           TINYINT(1) DEFAULT 1,
    CONSTRAINT fk_violation_fines_type FOREIGN KEY (violation_type_id)
        REFERENCES violation_types(violation_type_id)
) ENGINE=InnoDB;

CREATE TABLE fine_schedule_history (
    history_id          INT AUTO_INCREMENT PRIMARY KEY,
    violation_type_id   INT NOT NULL,
    first_offense_fine  DECIMAL(10,2) NULL,
    second_offense_fine DECIMAL(10,2) NULL,
    third_offense_fine  DECIMAL(10,2) NULL,
    fixed_fine          DECIMAL(10,2) NULL,
    legal_reference     VARCHAR(150) NULL,
    effective_date      DATE NOT NULL,
    changed_by          INT NULL,
    changed_at          DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_fine_history_type FOREIGN KEY (violation_type_id)
        REFERENCES violation_types(violation_type_id)
) ENGINE=InnoDB;

CREATE INDEX idx_violation_fines_type ON violation_fines(violation_type_id);

-- ----------------------------------------------------------------------------
-- settlement_verifications  (external settlement verification records)
-- ----------------------------------------------------------------------------
CREATE TABLE settlement_verifications (
    verification_id   INT AUTO_INCREMENT PRIMARY KEY,
    top_permit_id     INT NOT NULL UNIQUE,
    verified_by       INT NOT NULL,
    verified_at       DATETIME DEFAULT CURRENT_TIMESTAMP,
    verification_remarks VARCHAR(255),
    CONSTRAINT fk_settlement_verifications_permit FOREIGN KEY (top_permit_id)
        REFERENCES top_permits(top_permit_id),
    CONSTRAINT fk_settlement_verifications_personnel FOREIGN KEY (verified_by)
        REFERENCES personnel(personnel_id)
) ENGINE=InnoDB;

CREATE INDEX idx_settlement_verifications_permit ON settlement_verifications(top_permit_id);

-- ----------------------------------------------------------------------------
-- Region XI database guards
-- These enforce the restriction even for direct SQL, not only the Java UI.
-- ----------------------------------------------------------------------------
DELIMITER $$

CREATE TRIGGER trg_regions_region_xi_bi BEFORE INSERT ON regions
FOR EACH ROW
BEGIN
    IF NEW.region_code <> 'XI' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'TVMIS is restricted to LTO Region XI (Davao Region).';
    END IF;
END$$

CREATE TRIGGER trg_regions_region_xi_bu BEFORE UPDATE ON regions
FOR EACH ROW
BEGIN
    IF NEW.region_code <> 'XI' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'TVMIS is restricted to LTO Region XI (Davao Region).';
    END IF;
END$$

CREATE TRIGGER trg_lto_offices_region_xi_bi_v2 BEFORE INSERT ON lto_offices
FOR EACH ROW
BEGIN
    IF NEW.is_authorized <> 1 OR NOT EXISTS (SELECT 1 FROM regions r
                   WHERE r.region_id = NEW.region_id AND r.region_code = 'XI') THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Only authorized LTO Region XI offices may be stored.';
    END IF;
END$$

CREATE TRIGGER trg_lto_offices_region_xi_bu_v2 BEFORE UPDATE ON lto_offices
FOR EACH ROW
BEGIN
    IF NEW.is_authorized <> 1 OR NOT EXISTS (SELECT 1 FROM regions r
                   WHERE r.region_id = NEW.region_id AND r.region_code = 'XI') THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Only authorized LTO Region XI offices may be stored.';
    END IF;
END$$

CREATE TRIGGER trg_employees_region_xi_bi BEFORE INSERT ON employees
FOR EACH ROW
BEGIN
    IF NOT EXISTS (SELECT 1 FROM lto_offices o
                   JOIN regions r ON r.region_id = o.region_id
                   WHERE o.office_id = NEW.office_id AND r.region_code = 'XI') THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'LTO employees must be assigned to an authorized LTO Region XI office.';
    END IF;
END$$

CREATE TRIGGER trg_employees_region_xi_bu BEFORE UPDATE ON employees
FOR EACH ROW
BEGIN
    IF NOT EXISTS (SELECT 1 FROM lto_offices o
                   JOIN regions r ON r.region_id = o.region_id
                   WHERE o.office_id = NEW.office_id AND r.region_code = 'XI') THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'LTO employees must be assigned to an authorized LTO Region XI office.';
    END IF;
END$$

CREATE TRIGGER trg_user_accounts_region_xi_bi BEFORE INSERT ON user_accounts
FOR EACH ROW
BEGIN
    IF NOT EXISTS (SELECT 1 FROM employees e
                   JOIN lto_offices lo ON lo.office_id = e.office_id
                   JOIN regions r ON r.region_id = lo.region_id
                   WHERE e.employee_id = NEW.employee_id
                   AND r.region_code = 'XI') THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Accounts must belong to a Region XI employee.';
    END IF;
    IF NEW.account_status <> 'PENDING' THEN
        SET NEW.account_status = 'PENDING';
    END IF;
END$$

CREATE TRIGGER trg_user_accounts_region_xi_bu BEFORE UPDATE ON user_accounts
FOR EACH ROW
BEGIN
    IF NOT EXISTS (SELECT 1 FROM employees e
                   JOIN lto_offices lo ON lo.office_id = e.office_id
                   JOIN regions r ON r.region_id = lo.region_id
                   WHERE e.employee_id = NEW.employee_id
                   AND r.region_code = 'XI') THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Accounts must belong to a Region XI employee.';
    END IF;
    IF NEW.account_status = 'ACTIVE' AND NOT EXISTS (
            SELECT 1 FROM employees e
            WHERE e.employee_id = NEW.employee_id
              AND e.approval_status = 'APPROVED') THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Account cannot be activated before administrator approval.';
    END IF;
END$$

DELIMITER ;

-- ============================================================================
-- END OF SCHEMA
-- ============================================================================

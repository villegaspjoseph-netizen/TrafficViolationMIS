-- ============================================================================
-- TRAFFIC VIOLATION MANAGEMENT INFORMATION SYSTEM (TVMIS)
-- Database: lto_system
-- Design: Third Normal Form (3NF), InnoDB
-- ============================================================================

CREATE DATABASE IF NOT EXISTS lto_system
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE lto_system;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS activity_logs;
DROP TABLE IF EXISTS archives;
DROP TABLE IF EXISTS payments;
DROP TABLE IF EXISTS violations;
DROP TABLE IF EXISTS violation_types;
DROP TABLE IF EXISTS vehicles;
DROP TABLE IF EXISTS violators;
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
    personnel_id    INT AUTO_INCREMENT PRIMARY KEY,
    full_name       VARCHAR(100) NOT NULL,
    employee_id     VARCHAR(30)  UNIQUE,
    email           VARCHAR(100),
    contact_number  VARCHAR(20),
    office_branch   VARCHAR(100),
    address         VARCHAR(255),
    position        VARCHAR(100),
    created_at      DATETIME     DEFAULT CURRENT_TIMESTAMP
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
-- 5. vehicles  (many-to-one to violators)
-- ----------------------------------------------------------------------------
CREATE TABLE vehicles (
    vehicle_id      INT AUTO_INCREMENT PRIMARY KEY,
    violator_id     INT          NOT NULL,
    plate_number    VARCHAR(20)  NOT NULL UNIQUE,
    vehicle_type    VARCHAR(50),
    brand           VARCHAR(50),
    model           VARCHAR(50),
    color           VARCHAR(30),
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
    violation_date     DATETIME NOT NULL,
    violation_location VARCHAR(255),
    description        TEXT,
    fine_amount        DECIMAL(10,2) NOT NULL,
    payment_status     ENUM('UNPAID','PAID','PARTIAL') DEFAULT 'UNPAID',
    created_at         DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at         DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_violations_violator     FOREIGN KEY (violator_id)      REFERENCES violators(violator_id),
    CONSTRAINT fk_violations_vehicle      FOREIGN KEY (vehicle_id)       REFERENCES vehicles(vehicle_id) ON DELETE SET NULL,
    CONSTRAINT fk_violations_personnel    FOREIGN KEY (personnel_id)     REFERENCES personnel(personnel_id),
    CONSTRAINT fk_violations_violation_type FOREIGN KEY (violation_type_id) REFERENCES violation_types(violation_type_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 8. payments  (one-to-one with violations; DB transactions used in Java)
-- ----------------------------------------------------------------------------
CREATE TABLE payments (
    payment_id       INT AUTO_INCREMENT PRIMARY KEY,
    violation_id     INT          NOT NULL UNIQUE,
    payment_date     DATETIME     NOT NULL,
    amount_paid      DECIMAL(10,2) NOT NULL,
    payment_method   VARCHAR(50),
    receipt_number   VARCHAR(50)  NOT NULL UNIQUE,
    payment_status   VARCHAR(20)  DEFAULT 'PAID',
    created_at       DATETIME     DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_payments_violation FOREIGN KEY (violation_id)
        REFERENCES violations(violation_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 9. archives  (historical preservation, no permanent deletion of payments)
-- ----------------------------------------------------------------------------
CREATE TABLE archives (
    archive_id    INT AUTO_INCREMENT PRIMARY KEY,
    violation_id  INT          NOT NULL UNIQUE,
    archived_at   DATETIME     DEFAULT CURRENT_TIMESTAMP,
    archived_by   INT,
    reason        VARCHAR(255),
    restored_at   DATETIME     NULL,
    restored_by   INT          NULL,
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
CREATE INDEX idx_payments_receipt      ON payments(receipt_number);
CREATE INDEX idx_payments_violation    ON payments(violation_id);
CREATE INDEX idx_activity_logs_personnel ON activity_logs(personnel_id);
CREATE INDEX idx_activity_logs_date    ON activity_logs(created_at);
CREATE INDEX idx_activity_logs_action  ON activity_logs(action);

-- ----------------------------------------------------------------------------
-- Sample reference data (violation types)
-- ----------------------------------------------------------------------------
INSERT INTO violation_types (violation_code, description, fine_amount) VALUES
('V001', 'Over speeding', 2000.00),
('V002', 'Reckless driving', 3000.00),
('V003', 'Driving without a license', 5000.00),
('V004', 'Expired vehicle registration', 2500.00),
('V005', 'No valid insurance', 2000.00),
('V006', 'Running a red light', 1500.00),
('V007', 'Illegal parking', 1000.00),
('V008', 'Failure to wear seatbelt', 1000.00),
('V009', 'Use of mobile phone while driving', 1500.00),
('V010', 'Smoke belching', 2000.00);

-- ----------------------------------------------------------------------------
-- Roles
-- ----------------------------------------------------------------------------
INSERT INTO roles (role_name, description) VALUES
('Administrator', 'Full access to the system'),
('LTO Field Officer', 'Dashboard, violators, vehicles, violations, payments'),
('LTO Traffic Enforcer', 'Search, verify, record violations'),
('Deputized Police Officer', 'Search, record violations, view history');

-- ----------------------------------------------------------------------------
-- Digital TOP (Temporary Operator's Permit) Tables
-- Mirrors the digital LTO Temporary Operator's Permit form design
-- ----------------------------------------------------------------------------
CREATE TABLE top_permits (
    top_permit_id      INT AUTO_INCREMENT PRIMARY KEY,
    permit_number      VARCHAR(30)  NOT NULL UNIQUE,
    last_name          VARCHAR(100) NOT NULL,
    first_name         VARCHAR(100) NOT NULL,
    middle_name        VARCHAR(100),
    address            VARCHAR(255),
    license_type       VARCHAR(50),
    license_number     VARCHAR(30),
    license_other      VARCHAR(100),
    plate_no           VARCHAR(20),
    file_no            VARCHAR(20),
    make_and_type      VARCHAR(100),
    engine_no          VARCHAR(50),
    chassis_no         VARCHAR(50),
    registered_owner   VARCHAR(100),
    owner_address      VARCHAR(255),
    place_apprehension VARCHAR(255),
    apprehension_date  DATE,
    apprehension_time  TIME,
    confiscated_items  VARCHAR(100),
    redemption_office  VARCHAR(100),
    notes_remarks      TEXT,
    officer_name       VARCHAR(100),
    dep_id_no          VARCHAR(30),
    unit_station       VARCHAR(100),
    created_at         DATETIME     DEFAULT CURRENT_TIMESTAMP,
    created_by         INT,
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
CREATE INDEX idx_top_violations_permit ON top_violations(top_permit_id);

-- ============================================================================
-- END OF SCHEMA
-- ============================================================================

-- ============================================================================
-- TVMIS Admin Panel Update Script
-- Database: lto_system
-- Design: Third Normal Form (3NF), InnoDB
-- Exclusive to LTO Region XI – Davao Region
--
-- This script adds missing tables, columns, and indexes required by the
-- redesigned Admin Panel (Personnel Management, Violation & Fine Management,
-- Activity Audit Trail). It is idempotent where MySQL supports it and safe
-- to run on existing installations.
-- ============================================================================

USE lto_system;

SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------------------------------------------------------
-- 1. districts table (3NF normalization)
-- Districts were previously stored as a denormalized text column on
-- lto_offices. This table normalizes them so the Personnel Management
-- panel can filter by district via a proper foreign key.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS districts (
    district_id     INT AUTO_INCREMENT PRIMARY KEY,
    region_id       INT          NOT NULL,
    district_name   VARCHAR(100) NOT NULL,
    district_code   VARCHAR(20)  NOT NULL UNIQUE,
    is_active       TINYINT(1)   NOT NULL DEFAULT 1,
    created_at      DATETIME     DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_districts_region FOREIGN KEY (region_id)
        REFERENCES regions(region_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 2. Add district_id foreign key column to lto_offices (if missing)
-- ----------------------------------------------------------------------------
-- Note: MySQL does not support ADD COLUMN IF NOT EXISTS before 8.0.29.
-- We guard with information_schema checks below.

-- ----------------------------------------------------------------------------
-- 3. Add violation_category column to violation_types (if missing)
-- The Violation & Fine Management panel requires a category for each
-- violation type (e.g., "Speeding", "Documentation", "Equipment",
-- "Parking", "Right of Way").
-- ----------------------------------------------------------------------------

-- ----------------------------------------------------------------------------
-- 4. Ensure violation_fines table has all required columns
-- ----------------------------------------------------------------------------

-- ----------------------------------------------------------------------------
-- 5. Indexes for search/filter performance on admin panels
-- ----------------------------------------------------------------------------

SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------------------------------------------------------
-- Conditional column additions (idempotent)
-- ----------------------------------------------------------------------------

-- district_id on lto_offices
SET @col_exists := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'lto_offices' AND column_name = 'district_id'
);
SET @sql := IF(@col_exists = 0,
    'ALTER TABLE lto_offices ADD COLUMN district_id INT NULL AFTER office_id, ADD CONSTRAINT fk_lto_offices_district FOREIGN KEY (district_id) REFERENCES districts(district_id)',
    'SELECT "lto_offices.district_id already exists" AS msg');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- violation_category on violation_types
SET @col_exists := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'violation_types' AND column_name = 'violation_category'
);
SET @sql := IF(@col_exists = 0,
    'ALTER TABLE violation_types ADD COLUMN violation_category VARCHAR(50) NULL AFTER description',
    'SELECT "violation_types.violation_category already exists" AS msg');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ----------------------------------------------------------------------------
-- Seed districts table with the nine LTO Region XI districts
-- ----------------------------------------------------------------------------
INSERT IGNORE INTO districts (region_id, district_name, district_code, is_active)
SELECT r.region_id, d.district_name, d.district_code, 1
FROM regions r
JOIN (
    SELECT 'Davao City'      AS district_name, 'DAV-CITY' AS district_code
    UNION ALL SELECT 'Digos City', 'DAV-DIGOS'
    UNION ALL SELECT 'Nabunturan', 'DAV-ORO'
    UNION ALL SELECT 'Tagum City', 'DAV-NORTE'
    UNION ALL SELECT 'Panabo City', 'DAV-NORTE'
    UNION ALL SELECT 'Island Garden City of Samal', 'DAV-NORTE'
    UNION ALL SELECT 'Malita', 'DAV-OCC'
    UNION ALL SELECT 'Mati City', 'DAV-ORIENTAL'
) d
WHERE r.region_code = 'XI';

-- ----------------------------------------------------------------------------
-- Update lto_offices to link each office to its district
-- ----------------------------------------------------------------------------
UPDATE lto_offices o
JOIN districts d ON d.district_name = o.district AND d.region_id = o.region_id
SET o.district_id = d.district_id
WHERE o.district_id IS NULL;

-- ----------------------------------------------------------------------------
-- Indexes for admin panel search/filter performance
-- ----------------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS idx_lto_offices_district ON lto_offices(district_id);
CREATE INDEX IF NOT EXISTS idx_lto_offices_region ON lto_offices(region_id);
CREATE INDEX IF NOT EXISTS idx_violation_types_category ON violation_types(violation_category);
CREATE INDEX IF NOT EXISTS idx_violation_types_code ON violation_types(violation_code);
CREATE INDEX IF NOT EXISTS idx_violation_types_active ON violation_types(is_active);
CREATE INDEX IF NOT EXISTS idx_personnel_employee_number ON personnel(employee_id);
CREATE INDEX IF NOT EXISTS idx_personnel_full_name ON personnel(full_name);
CREATE INDEX IF NOT EXISTS idx_user_accounts_username ON user_accounts(username);
CREATE INDEX IF NOT EXISTS idx_user_accounts_status ON user_accounts(account_status);
CREATE INDEX IF NOT EXISTS idx_employees_employee_number ON employees(employee_number);
CREATE INDEX IF NOT EXISTS idx_employees_approval_status ON employees(approval_status);
CREATE INDEX IF NOT EXISTS idx_activity_logs_personnel ON activity_logs(personnel_id);
CREATE INDEX IF NOT EXISTS idx_activity_logs_action ON activity_logs(action);
CREATE INDEX IF NOT EXISTS idx_activity_logs_created ON activity_logs(created_at);

-- ----------------------------------------------------------------------------
-- END OF UPDATE SCRIPT
-- ----------------------------------------------------------------------------

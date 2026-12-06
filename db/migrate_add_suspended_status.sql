-- ============================================================================
-- TVMIS Migration: Add SUSPENDED status support to employees table
-- Run this on existing installations that were created before the SUSPENDED
-- status was introduced.
-- Safe to run multiple times (idempotent where MySQL supports it).
-- ============================================================================

USE lto_system;

-- 1. Add SUSPENDED to employees.approval_status ENUM
-- (user_accounts.account_status already includes SUSPENDED via RegionXiSchema)
ALTER TABLE employees
  MODIFY COLUMN approval_status ENUM('PENDING','APPROVED','REJECTED','SUSPENDED')
    NOT NULL DEFAULT 'PENDING';

-- 2. Ensure suspended_at / suspended_by columns exist on employees
ALTER TABLE employees
  ADD COLUMN IF NOT EXISTS suspended_at DATETIME NULL AFTER approved_by,
  ADD COLUMN IF NOT EXISTS suspended_by INT NULL AFTER suspended_at,
  ADD CONSTRAINT IF NOT EXISTS fk_employees_suspended_by
    FOREIGN KEY (suspended_by) REFERENCES personnel(personnel_id) ON DELETE SET NULL;

-- 3. Ensure user_accounts.account_status includes SUSPENDED
ALTER TABLE user_accounts
  MODIFY COLUMN account_status ENUM('PENDING','ACTIVE','INACTIVE','REJECTED','SUSPENDED')
    NOT NULL DEFAULT 'PENDING';

-- 4. Indexes for personnel search / filter performance
CREATE INDEX IF NOT EXISTS idx_personnel_full_name   ON personnel(full_name);
CREATE INDEX IF NOT EXISTS idx_personnel_position    ON personnel(position);
CREATE INDEX IF NOT EXISTS idx_employees_employee_number ON employees(employee_number);
CREATE INDEX IF NOT EXISTS idx_user_accounts_username ON user_accounts(username);
CREATE INDEX IF NOT EXISTS idx_activity_logs_created_action ON activity_logs(created_at, action);

-- ============================================================================
-- END OF MIGRATION
-- ============================================================================

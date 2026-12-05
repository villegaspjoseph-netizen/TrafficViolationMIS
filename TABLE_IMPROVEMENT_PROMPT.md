# Personnel Table & Functionality Improvement Prompt — TVMIS

Use this prompt with an AI coding agent to improve the **Personnel Management** table and its functionality in TVMIS (Traffic Violation Management Information System, LTO Region XI — Davao Region). It covers the UI table, the service/DAO layer, and the MySQL database.

---

## Current state (what the image shows)

**Screen:** Personnel Management panel (`src/tvmis_villegas/ui/PersonnelManagementPanel.java`)

- Stat cards: Total Personnel, Approved, Pending Approval, Inactive
- Toolbar: Search, Status Filter (All Status, ACTIVE, INACTIVE, PENDING, REJECTED, SUSPENDED), Refresh, View Details, Approve, Reject, Activate, Deactivate
- Table columns: Personnel ID | Full Name | Employee Number | Position / Rank | Assigned LTO Office | District | Region | Username | Account Status | Registration Date | Last Login
- Row actions live in a "View Details" dialog with Approve / Reject / Deactivate buttons
- Backed by `PersonnelService` → `PersonnelDaoImpl` (MySQL, schema `lto_system`)

---

## What the analysis found

### Table / UI problems (`PersonnelManagementPanel.java`)

1. **N+1 query disaster.** `loadTable()` runs one query per row: `isActiveByPersonnel`, `getUserIdByPersonnel`, `getUsernameByUserId`, `getRegistrationDate`, `getLastLogin` — each opens its own JDBC connection. With N personnel the panel issues ~6N queries plus 4 stat-card queries.
2. **Status model is broken.** The panel recomputes status as only `ACTIVE` or `INACTIVE` from `users.is_active` (legacy table), so the filter's `PENDING`, `REJECTED`, `SUSPENDED` options never match anything. `user_accounts.account_status` (the real approval workflow status: PENDING/ACTIVE/INACTIVE/REJECTED) is ignored in the table.
3. **No pagination, no empty state.** All personnel load into a `DefaultTableModel`; when empty the whole table is hidden (`table.setVisible(model.getRowCount() > 0)`).
4. **Search re-queries on every keystroke** (`DocumentListener`) with no debouncing.
5. **Global toolbar actions + selection-only model** — no inline per-row actions; a misclick affects nothing until you remember to select a row.
6. Errors are swallowed (`catch (Exception ex)` → `ErrorReporter.unexpected`) so the user sees nothing when a query fails.

### Service / DAO problems

7. **`PersonnelDaoImpl.delete()`** updates `users.is_active = 0` (legacy auth table) instead of going through `user_accounts` / `RegionXiService.suspend` — parallel auth systems (`users` vs `user_accounts`) that drift out of sync.
8. **`PersonnelDaoImpl.map()`** computes `account_status` in SQL via `COALESCE(ua.account_status, IF(u.is_active=1,'ACTIVE','INACTIVE'))`, but the panel ignores it and recomputes from `users.is_active`.
9. `PersonnelServiceImpl.save/update` don't touch `employees` / `user_accounts` — personnel CRUD is disconnected from the approval workflow.

### Database problems (`db/tvmis_schema.sql`)

10. **Schema ↔ code drift.** `RegionXiService.suspend()` writes `account_status = 'SUSPENDED'` and `employees.approval_status = 'SUSPENDED'` plus `suspended_at` / `suspended_by` columns — but the schema defines `user_accounts.account_status` as `ENUM('PENDING','ACTIVE','INACTIVE','REJECTED')` (no SUSPENDED), `employees.approval_status` as `ENUM('PENDING','APPROVED','REJECTED')` (no SUSPENDED), and has no `suspended_at`/`suspended_by` columns. Suspend/re-activate will fail at the database level.
11. **Missing indexes** for the search columns used with `LIKE`: `personnel.full_name`, `personnel.position`, `employees.employee_number` — full table scans on every search.
12. **Duplicate credential system** (`users` + `user_accounts`) with hardcoded DB credentials left in scratch files `DBCheck.java`, `DBStructure.java`, `DropUseless.java` (`root` / `060324`).

---

## The prompt

> **Role:** Senior Java Swing backend engineer + MySQL database engineer.
>
> **Task:** Improve the Personnel Management table and functionality in TVMIS (`lto_system` database, LTO Region XI scope). Work across three layers: Swing UI (`PersonnelManagementPanel`), service/DAO (`PersonnelService`, `PersonnelDao`, `PersonnelDaoImpl`, `UserService`, `UserDaoImpl`, `RegionXiService`), and database schema (`db/tvmis_schema.sql`).
>
> **Constraints:**
> - Keep the Region XI restriction (DB triggers must still reject non-Region XI data).
> - Do not restructure the app shell (`MainApp.java`, sidebar, `TVMIS_villegas.java`, FlatLaf) and do not restyle `login.java` / `SignUp.java` (they are intentionally custom — see `UI_PROMPT.md`).
> - Every change must compile: `javac -source 17 -target 17 -cp "lib/mysql-connector-j-8.4.0.jar;lib/flatlaf-3.3.jar" ...`
> - All admin actions must keep writing audit logs via `ActivityLogService`.
>
> **Layer 1 — Database (`db/tvmis_schema.sql` + one-time migration SQL):**
> 1. Add `SUSPENDED` to `user_accounts.account_status` ENUM and to `employees.approval_status` ENUM.
> 2. Add `suspended_at DATETIME NULL` and `suspended_by INT NULL` (FK → `personnel(personnel_id)`) to `employees`.
> 3. Add indexes: `personnel(full_name)`, `personnel(position)`, `employees(employee_number)`, `user_accounts(username)` if missing, `activity_logs(created_at, action)`.
> 4. Provide a migration script (`db/migrate_add_suspended_status.sql`) with `ALTER TABLE` statements guarded so it is idempotent/runnable on existing installations.
>
> **Layer 2 — DAO / Service:**
> 1. Replace `PersonnelDaoImpl` per-row lookups with a single JOINed query that loads: personnel id, full name, employee number, position, office name, district, region name, username, account status (source of truth: `user_accounts.account_status`, fall back to `users.is_active` for legacy accounts), registration date (`user_accounts.created_at`), last login (`personnel.last_login`). Support optional keyword search (`full_name`, `employee_number`, `username`, `position`) and optional status filter in the same query with pagination (`LIMIT ?, ?`) and a separate count query.
> 2. Fix `PersonnelDaoImpl.delete()` — deprecate the raw `users.is_active = 0` update; route deactivation through `user_accounts.account_status = 'INACTIVE'` (or remove the method and route via `RegionXiService.suspend`).
> 3. Keep `PersonnelServiceImpl.save/update` but extend them to also create/update the matching `employees` row when an employee number/office is provided, and keep the legacy `users` table in sync where a `user_accounts` row does not exist.
> 4. `RegionXiService.suspend` / `reactivate` must now write `SUSPENDED` to `user_accounts.account_status` AND `employees.approval_status` with `suspended_at`/`suspended_by`, and toggle `users.is_active` consistently — all in one transaction.
>
> **Layer 3 — UI (`PersonnelManagementPanel`):**
> 1. Table loaded from the single JOINed query; no per-row DAO calls in the UI loop.
> 2. Filter options must match real stored statuses: All, PENDING, ACTIVE, INACTIVE, REJECTED, SUSPENDED (derived from `user_accounts.account_status` / legacy fallback).
> 3. Add pagination: page-size selector (25/50/100), Previous/Next, page info label; stat cards show totals across all pages.
> 4. Empty state: show `UiKit.emptyStatePanel(...)` (or a clear "No personnel found" message) instead of hiding the table.
> 5. Debounce search (≈300 ms) instead of querying on every keystroke; keep Enter-to-search.
> 6. Inline row actions: small action chip per row (Approve for PENDING, Reject for PENDING, Suspend for ACTIVE, Reactivate for INACTIVE/SUSPENDED, View Details). Keep the toolbar buttons but gate them on selection as today.
> 7. View Details dialog: show role, email, contact number, approved/rejected/suspended timestamps and the admin who acted; keep Approve/Reject/Deactivate with confirmation dialogs and audit logging.
> 8. Show a non-blocking error banner (via `UiKit.infoBanner` or `JOptionPane`) when DB queries fail instead of silently showing an empty table.
> 9. Role-aware: non-admin users see the table but the approve/reject/suspend actions stay disabled (already enforced by `Session.getInstance().isAdministrator()` — keep it).
>
> **Acceptance criteria:**
> - App compiles cleanly with no new warnings.
> - Personnel table loads with one query per page load/search/filter change (verify by SQL log or by timing: no per-row query burst).
> - Status filter reflects real account statuses; creating a PENDING registration (via Settings → Pending Registrations / SignUp) makes it appear with PENDING status, then Approve flips it to ACTIVE, Suspend flips to SUSPENDED, Reactivate flips back to ACTIVE — all visible in the table without restarting the app.
> - `RegionXiService.suspend` succeeds on a database with the migration applied (no ENUM or missing-column errors).
> - Pagination works: page 2 shows different rows; page size changes reflect immediately.
> - Empty table shows the empty-state panel when zero personnel match.
> - Login still works with `admin` / `admin123`; dashboard navigation unaffected.
> - Hardcoded credentials removed from scratch files (`DBCheck.java`, `DBStructure.java`, `DropUseless.java`) or the files deleted; add them to `.gitignore` if kept.
>
> **Deliverables:**
> 1. Patched `src/tvmis_villegas/ui/PersonnelManagementPanel.java`.
> 2. Patched DAO/service files (`PersonnelDaoImpl`, `PersonnelDao`, `PersonnelServiceImpl`, `UserDaoImpl`, `RegionXiService`) with comments explaining the single-query change.
> 3. Updated `db/tvmis_schema.sql` (new ENUM values + columns + indexes) and new `db/migrate_add_suspended_status.sql`.
> 4. Short `PERSONNEL_TABLE_CHANGELOG.md` listing per-file: what changed, why, and what was intentionally left alone.
>
> **How to verify:** Start the app, log in as admin, open Personnel Management, confirm stat cards and table match the database directly (`SELECT COUNT(*) FROM personnel` etc.), run an approve → suspend → reactivate cycle on one account and watch the status badge and filter counts update. Run a search and confirm only one page of rows loads.

---

## Suggested order of work

1. Apply the database migration first (schema + indexes), then `RegionXiService.suspend/reactivate` will work.
2. Rewrite `PersonnelDaoImpl.findAll`/`search` as the single paginated JOINed query.
3. Rebuild `PersonnelManagementPanel.loadTable` around that query + pagination + empty state + debounced search + inline row actions.
4. Fix `PersonnelDaoImpl.delete()` and keep `users`/`user_accounts` in sync.
5. Compile, run, and verify the approve → suspend → reactivate cycle end-to-end.

---

### Related existing file

`UI_PROMPT.md` in this repo covers a separate UI-only polish pass (toolkit consistency, stat cards, badges, form spacing). This prompt is complementary: it is about the **table data flow, functionality, and database**, not visual restyling. Do not merge the two unless you want one combined session.
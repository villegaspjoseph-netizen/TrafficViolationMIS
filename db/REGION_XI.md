TVMIS — LTO Region XI (Davao Region) access control
===================================================

The application is now exclusive to LTO Region XI – Davao Region. The
restriction is enforced in three layers:

1. Registration UI — only the nine authorized offices are offered.
2. Java backend — office, province, city and region are read from MySQL;
   registration and login validate the same database rows.
3. MySQL — foreign keys and triggers reject non-Region XI data and force new
   accounts to PENDING until an administrator approves them.

Tables
------
regions         One row: ('XI', 'REGION XI – DAVAO REGION').
lto_offices     The nine authorized offices; each row stores its province and
                city/municipality. Foreign key to regions.
employees       One row per registered employee: personnel link, Employee ID
                Number (unique), position, office, email (unique), contact and
                approval status.
user_accounts   Credentials + approval status, linked to employees and the
                legacy users table.
region_xi_legacy One-time registry of accounts that existed before Region XI
                enforcement. It keeps the bootstrap administrator and older
                demo accounts working without reopening the approval bypass
                for personnel created later.

The existing personnel/users/roles tables are kept so all current CRUD
modules continue to work. A registration writes to both the legacy tables
and the new tables in one transaction.

Authorized offices and automatic location
-----------------------------------------
LTO Davao City North             Davao del Sur     Davao City
LTO Davao City South             Davao del Sur     Davao City
LTO Digos District Office        Davao del Sur     Digos City
LTO Davao de Oro District Office Davao de Oro      Nabunturan
LTO Tagum District Office        Davao del Norte   Tagum City
LTO Panabo District Office       Davao del Norte   Panabo City
LTO Samal District Office        Davao del Norte   Island Garden City of Samal
LTO Malita District Office       Davao Occidental  Malita
LTO Mati District Office         Davao Oriental    Mati City

Registration and approval flow
------------------------------
1. Sign-up form loads offices with:
       SELECT ... FROM lto_offices JOIN regions ... WHERE region_code = 'XI'
2. Selecting an office fills Province and City / Municipality from that row.
3. Submit validates required fields, email/contact format, password match,
   password length, unique Employee ID, unique email and unique username.
4. The transaction inserts personnel -> users (is_active = 0) -> employees
   (PENDING) -> user_accounts (PENDING).
5. Sign-in is blocked with "Your registration is awaiting administrator
   approval".
6. Administrator opens Settings -> Pending Registrations, then Approve.
   Approval updates employees to APPROVED, user_accounts to ACTIVE and
   users.is_active to 1.

Database bootstrap
------------------
`RegionXiSchema.ensure(...)` runs automatically on the first login/start and
is idempotent. It creates the four tables, inserts the region and the nine
offices, adds missing legacy columns, and installs the triggers.

`db/tvmis_schema.sql` is the full fresh-install schema, including the same
tables, seed data and triggers.

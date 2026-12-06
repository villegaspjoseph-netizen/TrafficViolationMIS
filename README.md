# TrafficViolationMIS (TVMIS — LTO Region XI)

Traffic Violation Management Information System for **LTO Regional Office No. XI (Davao Region)**, modernized with a responsive **JavaFX 23** desktop UI backed by MySQL.

## Requirements

- **JDK 21+** (tested with JDK 25 + `--release 21`)
- **Apache Maven 3.8+**
- **MySQL 8.x** (`lto_system` schema; defaults configured in [src/db.properties](src/db.properties))

## Running the Application

```powershell
mvn javafx:run
```

## Key Features & Modules

- **Authentication & Registration** (`LoginView`, `SignUpView`): Split-pane sign-in with role verification, show/hide password toggle, inline error banners, and cascading Region XI registration (`Province → City/Municipality → Barangay`) with administrator approval workflow.
- **Executive Dashboard** (`DashboardView`): Role-tailored KPI cards, quick-action launcher, personnel summary strip, and recent violations / Digital T.O.P. tables.
- **Traffic Apprehension** (`ApprehensionView`): Guided 3-step workflow (Violator Profile → Vehicle Registration → Violation Recording) with automatic offense-tier fine calculation (`FineCalculationService`).
- **Violation Records** (`ViolationRecordsView`): Searchable, filterable citation registry with payment marking, archive/restore, detail inspection, and direct Digital T.O.P. handoff.
- **Official Digital T.O.P. Generator & Registry** (`DigitalTopView`, `DigitalTopRecordsView`): Live zoomable A4 T.O.P. preview, settlement countdown, PDF export, native JavaFX printing, and external O.R. settlement verification.
- **Administration** (`PersonnelAdminView`, `ViolationFineView`, `AuditLogsView`): Staff approval & directory management, tiered violation/fine schedule editor, and CSV-exportable security audit trail.

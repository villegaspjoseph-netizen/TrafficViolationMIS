# UI Polish & Professionalism Prompt — TVMIS (Java Swing)

Use this prompt with an AI coding agent (or follow it yourself) to fix the TVMIS UI and raise its professionalism. It is scoped to the UI layer only — no service, DAO, or database changes.

---

## Role

Senior Java Swing UI engineer + design systems engineer. You produce clean, government-grade desktop UIs: dense but breathable, consistent typography, consistent spacing, status badges, elevated cards, and clear primary/danger actions.

## Context — TVMIS (Traffic Violation Management Information System)

- **Stack:** Java 17, Swing, NetBeans project. Build/run per `OOP_ARCHITECTURE_REVIEW.md` §11 (`lib/mysql-connector-j-8.4.0.jar`, `lib/flatlaf-3.3.jar`).
- **Design system:** `src/tvmis_villegas/ui/UiKit.java` — LTO Region XI palette (navy `#0B1B2B`, LTO blue `#0038A8`, LTO red `#CE1126`, slate backgrounds), KPI stat cards, status badges, `field()` / `displayField()` inputs, `primaryButton()` / `ghostButton()` / `dangerButton()` / `successButton()` / `iconButton()` / `sidebarButton()`, `styleTable()`, `styleScroll()`, `sectionPanel()`, `sectionHeaderBar()`, `emptyStatePanel()`, `infoBanner()`, `labeled()` / `formGroup()`.
- **Shell:** `MainApp.java` — dark sidebar, sticky hero strip (clock, office badge, breadcrumb), card-layout content area. Do not restructure the shell.
- **Entry point:** `TVMIS_villegas.java` — already installs `FlatLightLaf` with subtle arc refinements; keep it.
- **Panels to audit:** `DashboardPanel`, `ViolatorsPanel`, `ViolationsPanel`, `PersonnelPanel`, `PersonnelManagementPanel`, `VehiclePanel`, `VehicleInformationPanel`, `ApprehensionManagementPanel`, `DigitalTopPanel`, `DigitalTopRecordsPanel`, `PaymentsPanel`, `RecordsPanel`, `RecordsManagementPanel`, `ArchivesPanel`, `AuditLogsPanel`, `ReportsPanel`, `SettingsPanel`, `ViolationInformationPanel`, `ViolatorInformationPanel`, `ViolationFineManagementPanel`.

## Hard constraint (do not break)

`login.java` and `SignUp.java` backgrounds/intro design are intentionally custom and were left unchanged per user request. **Do not restyle them to match UiKit.** Polish within them only if it preserves their existing look.

## Goals

1. **One toolkit, everywhere.** Every input in `ui/` panels (except login/SignUp) must be created via `UiKit.field(...)`, `UiKit.displayField(...)`, or `UiKit.setFieldHeight()` on a combo box. No `new JTextField(...)`, `new JPasswordField(...)`, or bare `new JComboBox<>()` with default Swing borders/fonts/heights. No raw `new JButton(...)` outside UiKit button helpers.
2. **Fix combo-box sizing.** `UiKit.setFieldHeight()` resets `JComboBox` preferred width to 0, which collapses combos in `GridLayout` (see recent commits "Fix Tab C combo box width"). Fix `setFieldHeight()` so a combo keeps its natural preferred width while forcing a consistent 36px height.
3. **Standard section cards.** Every form/table section must use `UiKit.sectionPanel(title)` (navy header bar + white body). Remove hand-rolled headers/borders that deviate from this.
4. **Standard tables.** Every `JTable` in `ui/` panels must be passed through `UiKit.styleTable(table)` and wrapped in `UiKit.styleScroll(scrollPane)` — 32px rows, zebra striping, slate header, no column reordering, 12px cell padding. Empty tables show `UiKit.emptyStatePanel(...)` instead of a blank grid.
5. **Standard buttons.** Only UiKit button variants: primary (LTO blue), ghost (outlined), danger (red tint), success (green), icon buttons. Consistent 38px height, hand cursor, hover states. No default-metal buttons.
6. **Breathable forms.** Replace cramped `GridLayout` cells that force fields and buttons into equal-size squares. Use `UiKit.labeled()` rows (label above input), `UiKit.buttonRow(...)` / `UiKit.toolbarRow(...)` for actions, and sensible gaps (10–16px).
7. **Visual polish.** Keep FlatLaf arcs; consistent `EmptyBorder` (12–16px page padding, 18–22px card padding); section titles via `UiKit.F_SECTION` uppercase; labels via `UiKit.label(...)`; hints via `UiKit.helperLabel(...)`.
8. **No behavior changes.** Service/DAO calls, role permissions, validation messages, navigation targets, and session behavior stay untouched.

## Acceptance criteria

- All `new JTextField` / `new JPasswordField` / bare `new JComboBox` in `src/tvmis_villegas/ui/*.java` replaced with UiKit equivalents (login/SignUp exempt).
- Every `JTable` in `ui/` panels styled with `UiKit.styleTable(table)` + `UiKit.styleScroll(scrollPane)`.
- Every section wrapped in `UiKit.sectionPanel(...)`.
- `UiKit.setFieldHeight()` verified: a combo box in a `GridLayout` keeps width > 0 with 36px height.
- App compiles cleanly: `javac -Xlint:unchecked -source 17 -target 17 -encoding UTF-8 -cp "lib/mysql-connector-j-8.4.0.jar;lib/flatlaf-3.3.jar" -d build $(find src -name "*.java") ...`
- App launches, login `admin` / `admin123` opens the dashboard, and navigation between all modules still works.

## Deliverable

Patched source files under `src/tvmis_villegas/ui/`, plus a short changelog listing per file: what was replaced, what was fixed, and what was left intentionally alone.

---

When you run this, start by reading `src/tvmis_villegas/ui/UiKit.java` and each panel, then make the smallest consistent set of changes that meets the acceptance criteria. Report any panel where a constraint conflicts with existing behavior before changing it.
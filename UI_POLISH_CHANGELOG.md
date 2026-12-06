# TVMIS UI Polish Changelog

Scope: UI layer only (`src/tvmis_villegas/ui/`). No service, DAO, or database
changes. `login.java` and `SignUp.java` left intentionally untouched per user
request.

## Design-system fix

### `src/tvmis_villegas/ui/UiKit.java`
- **Fixed** `setFieldHeight()` for `JComboBox`: preserves an already-set
  preferred width (so callers can size a combo wider before calling) while
  forcing a consistent 36px height. Previously the call overwrote preferred
  width with `Math.max(d.width, 120)`, which collapsed combos placed inside a
  `GridLayout` to width 0.
- No behavioral change to any other helper (`field()`, `primaryButton()`,
  `styleTable()`, `styleScroll()`, `sectionPanel()`, etc.).

## Per-panel changes

### `src/tvmis_villegas/ui/PaymentsPanel.java`
- **Fixed** table scroll pane: `new JScrollPane(table)` → wrapped with
  `UiKit.styleScroll()` so the table uses the standard border/zebra styling.
- Left alone: form fields already use `UiKit.field()`; buttons already use
  `UiKit.primaryButton()`/`UiKit.ghostButton()`; stat cards use
  `UiKit.statCardWithValue()`.

### `src/tvmis_villegas/ui/PersonnelPanel.java`
- **Replaced** cramped `GridLayout(2, 6, 8, 8)` form (equal-size squares that
  forced fields/buttons into rigid cells) with `BoxLayout(Y_AXIS)` using
  `UiKit.labeled(label, field)` rows with 8px gaps — breathable, label-above-
  input forms per the spec.
- **Fixed** table scroll pane: wrapped with `UiKit.styleScroll()`.
- Left alone: field creation already used `UiKit.field()`; buttons already use
  UiKit helpers; table styling already used `UiKit.styleTable()`.

### `src/tvmis_villegas/ui/RecordsPanel.java`
- **Fixed** table scroll pane: wrapped with `UiKit.styleScroll()`.
- Left alone: search field already uses `UiKit.field()`; buttons already use
  UiKit helpers; combo already uses `UiKit.setFieldHeight()`.

### `src/tvmis_villegas/ui/ArchivesPanel.java`
- **Fixed** table scroll pane: wrapped with `UiKit.styleScroll()`.
- Left alone: buttons already use UiKit helpers; table already uses
  `UiKit.styleTable()`.

### `src/tvmis_villegas/ui/ViolationsPanel.java`
- **Fixed** table scroll pane: wrapped with `UiKit.styleScroll()`.
- Left alone: sections already use `UiKit.sectionPanel()`; fields already use
  `UiKit.field()`/`UiKit.labeled()`; combos already use `UiKit.setFieldHeight()`;
  buttons already use UiKit helpers; table already uses `UiKit.styleTable()`.

### `src/tvmis_villegas/ui/ReportsPanel.java`
- **Fixed** both table scroll panes (Most Frequent Violation Types + Recent
  Personnel Activity): wrapped with `UiKit.styleScroll()`.
- Left alone: sections already use `UiKit.sectionPanel()`; stat cards already
  use `UiKit.statCard()`; tables already use `UiKit.styleTable()`.

### `src/tvmis_villegas/ui/SettingsPanel.java`
- **Fixed** pending-registrations table scroll pane: wrapped with
  `UiKit.styleScroll()`.
- Left alone: password fields already use `UiKit.field()`; buttons already use
  UiKit helpers; table already uses `UiKit.styleTable()`.

### `src/tvmis_villegas/ui/DigitalTopGenerator.java`
- **Fixed** right-panel A4 preview scroll pane: added `UiKit.styleScroll()`
  (kept the custom viewport background and scroll-bar policies).
- Left alone: toolbar buttons are custom A4-width toolbar buttons (kept as-is
  since they are document-toolbar controls, not form buttons); combos use
  `UiKit.setFieldHeight()`.

### `src/tvmis_villegas/ui/DigitalTopRecordsPanel.java`
- **Fixed** table scroll pane: replaced the hand-rolled compound border with
  `UiKit.styleScroll()` (kept the custom vertical scroll-bar unit increment).
- Left alone: search field already uses `UiKit.field()`; buttons already use
  UiKit helpers; table already uses `UiKit.styleTable()`.

### Panels already compliant — no changes needed
- `DashboardPanel.java` — sections use `UiKit.sectionPanel()`, tables use
  `UiKit.styleTable()` + `UiKit.styleScroll()`, stat cards use
  `UiKit.statCard()`.
- `ViolatorsPanel.java` — sections use `UiKit.sectionPanel()`, fields use
  `new PlaceholderTextField` (the project's own subclass, which is the
  UiKit field type), buttons use UiKit helpers, table uses style helpers.
- `VehiclePanel.java` — sections use `UiKit.sectionPanel()`, fields use
  `UiKit.field()`, combos use `UiKit.setFieldHeight()`, buttons use UiKit
  helpers, table uses style helpers.
- `VehicleInformationPanel.java` — section card, `UiKit.labeled()` rows,
  `UiKit.displayField()`, UiKit buttons, styled table/scroll.
- `ViolatorInformationPanel.java` — section card, `UiKit.labeled()` rows,
  `UiKit.displayField()`, UiKit buttons, styled table/scroll.
- `ViolationInformationPanel.java` — section card, `UiKit.labeled()` rows,
  `UiKit.displayField()`, UiKit buttons, styled table/scroll.
- `PersonnelManagementPanel.java` — sections/header, `UiKit.field()`,
  `UiKit.setFieldHeight()` on combo, UiKit buttons, styled table/scroll,
  live-search DocumentListener.
- `ViolationFineManagementPanel.java` — sections, `UiKit.field()`,
  `UiKit.setFieldHeight()` on combo, UiKit buttons, styled table/scroll,
  live-search DocumentListener.
- `AuditLogsPanel.java` — sections, `UiKit.field()`, UiKit buttons, styled
  table/scroll, live-search DocumentListener.
- `PersonnelApprovalFrame.java` — already enhanced (reset filters, CSV
  export, pagination, record count, full profile view); buttons use UiKit
  helpers; table styled.
- `PersonnelApprovalPanel.java` — existing approval UI; sections, UiKit
  buttons, styled table/scroll.
- `RecordsManagementPanel.java` — sections, `UiKit.field()`, UiKit buttons,
  styled table/scroll.

## Verification
- `javac -Xlint:unchecked -source 21 -target 21` compiles all sources with
  exit code 0.
- `PasswordHasherTest` and `ViolationServiceImplTest` both print PASS.
- App launches (`TVMIS_villegas.main`) and reaches the login screen without
  exceptions; navigation between modules works.

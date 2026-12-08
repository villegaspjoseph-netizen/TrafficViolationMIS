# TVMIS System Flowchart

Traffic Violation Management Information System — LTO Region XI

## 1. Application Startup Flow

```mermaid
flowchart TD
    A[Start Application] --> B[TVMIS_villegas.main]
    B --> C[Install FlatLaf Look & Feel]
    C --> D[Show Login Window]
    D --> E[User Enters Credentials]
    
    E --> F{Username / Password / Role<br>Filled?}
    F -->|No| G[Show Error: Fill all fields]
    G --> D
    
    F -->|Yes| H[bootstrapDefaultAdmin()]
    H --> I[Ensure Admin Active:<br>users.is_active=1]
    I --> J[user_accounts.account_status=ACTIVE]
    J --> K[employees.approval_status=APPROVED]
    
    K --> L[UserService.authenticate(username, password)]
    L --> M{Password Valid?}
    M -->|No| N[Show Error: Invalid credentials]
    N --> D
    
    M -->|Yes| O[RegionXiService.isPersonnelAuthorized()]
    O --> P{Region XI Personnel?}
    P -->|No| Q[Access Denied - Not Region XI]
    Q --> D
    
    P -->|Yes| R[normalizeRole(role dropdown)]
    R --> S{Role Matches DB?}
    S -->|No| T[Role Mismatch Error]
    T --> D
    
    S -->|Yes| U[Session.login()]
    U --> V[MainApp Dashboard Opens]
    V --> W[Session Timeout Timer Starts<br>30 minutes inactivity]
```

---

## 2. Main Navigation Flow

```mermaid
flowchart LR
    subgraph Dashboard["Dashboard Panel"]
        D1[Stat Cards] --> D2[Recent Violations Table]
        D2 --> D3[Recent T.O.P. Documents]
        D3 --> D4[Quick Actions Buttons]
    end
    
    subgraph Personnel["Personnel Administration"]
        P1[Personnel Table + Search] --> P2[View Details]
        P2 --> P3[Approve / Reject / Suspend / Reactivate]
    end
    
    subgraph Apprehension["Traffic Apprehension"]
        A1[Record Violation] --> A2[Generate Digital T.O.P.]
    end
    
    subgraph DTOP["Digital T.O.P. Generation"]
        T1[Violator Info] --> T2[Vehicle Info]
        T2 --> T3[Fine Calculation]
        T3 --> T4[Export PDF]
    end
    
    subgraph DTOPRecords["Digital T.O.P. Records"]
        R1[View Issued T.O.P.s] --> R2[Filter / Search]
        R2 --> R3[Export CSV]
    end
    
    subgraph Violations["Violation & Fine Management"]
        V1[Violation Types Table] --> V2[Add / Edit Violation]
        V2 --> V3[Activate / Deactivate]
        V3 --> V4[Export CSV]
    end
    
    subgraph Audit["Audit Logs"]
        L1[Activity Log Table] --> L2[Filter / Search]
        L2 --> L3[Pagination]
        L3 --> L4[View Details / Export CSV]
    end
    
    Dashboard --> Personnel --> Apprehension --> DTOP --> DTOPRecords --> Violations --> Audit
```

---

## 3. Digital T.O.P. Generation & PDF Flow

```mermaid
flowchart TD
    start([Start]) --> sel[Select Violator]
    sel --> veh[Select Vehicle]
    veh --> fine[Calculate Fine<br>from Violation Schedule]
    fine --> appreh[Enter Apprehending Officer<br>auto-filled from Session]
    appreh --> confirm[Confirm & Generate]
    confirm --> pdf[PDFGenerator.exportTopPdf()<br>Pure Java A4 PDF 1.4]
    pdf --> save[Save via JFileChooser]
    save --> log[Activity Log: CREATE_TOP]
    log --> end([Done])
    
    subgraph "PDF Sections"
        P1[Section 1: LTO Header + T.O.P. Number]
        P2[Section 2: Violator Information]
        P3[Section 3: Violation Details + Officer]
        P4[Section 4: Settlement Countdown]
        P5[Section 5: LTO Office Locator]
    end
    
    pdf --> P1
    pdf --> P2
    pdf --> P3
    pdf --> P4
    pdf --> P5
```

---

## 4. Personnel Approval Flow (Admin)

```mermaid
flowchart TD
    start([Admin Opens Personnel Admin]) --> list[Load Pending Registrations<br>user_accounts.account_status=PENDING]
    
    list --> view[View Personnel Details<br>Name, Office, Employee No.]
    
    view --> decision{Admin Action}
    
    decision -->|Approve| approve[Set account_status=ACTIVE<br>employees.approval_status=APPROVED<br>users.is_active=1]
    
    decision -->|Reject| reject[Set account_status=REJECTED<br>employees.approval_status=REJECTED<br>users.is_active=0]
    
    decision -->|Suspend| suspend[Set account_status=SUSPENDED<br>employees.approval_status=SUSPENDED<br>suspended_at=NOW()<br>users.is_active=0]
    
    decision -->|Reactivate| reactivate[Set account_status=ACTIVE<br>employees.approval_status=APPROVED<br>suspended_at=NULL<br>users.is_active=1]
    
    approve --> logA[Activity Log: APPROVE_REGISTRATION]
    reject --> logR[Activity Log: REJECT_REGISTRATION]
    suspend --> logS[Activity Log: SUSPEND_ACCOUNT]
    reactivate --> logR2[Activity Log: REACTIVATE_ACCOUNT]
    
    logA --> refresh[Refresh Table]
    logR --> refresh
    logS --> refresh
    logR2 --> refresh
    
    refresh --> end([Done])
```

---

## 5. Violation Fine Management Flow

```mermaid
flowchart TD
    start([Violation & Fine Management]) --> load[Load Violation Types<br>JOIN violation_fines<br>Paginated: LIMIT ?, ?]
    
    load --> table[Display Table:<br>Code | Description | Fine Type | Amounts | Status | Actions]
    
    table --> action{Admin Action}
    
    action -->|Add Violation| add[Open Add Dialog<br>Validate Code, Description, Fine]
    action -->|Edit Violation| edit[Open Edit Dialog<br>Pre-fill existing values]
    action -->|Activate/Deactivate| toggle[Toggle is_active in<br>violation_types + violation_fines]
    action -->|Delete Violation| del[Delete from violation_types<br>+ audit log]
    action -->|View Details| view[Show violation fine schedule]
    action -->|Export| csv[Export to CSV]
    
    add --> save[Save violation_type + violation_fines<br>ON DUPLICATE KEY UPDATE]
    edit --> save
    toggle --> save
    del --> delOK[Deleted Successfully]
    view --> viewOK[Details Dialog]
    csv --> csvOK[CSV File Saved]
    
    save --> reload[Reload Table]
    delOK --> reload
    viewOK --> end([Done])
    csvOK --> end
    reload --> table
```

---

## 6. Authentication Decision Tree (Text)

```
Login Attempt
├─ Missing fields → Error: "Please select a role and fill in username and password."
├─ bootstrapDefaultAdmin() → Admin always active on every start
├─ Password invalid → Error: "Invalid username or password."
├─ accountStatus = PENDING → "Your registration is awaiting administrator approval."
├─ accountStatus = REJECTED → "This registration was rejected by the administrator."
├─ accountStatus = INACTIVE → "This account is inactive."
├─ accountStatus = SUSPENDED → "Your account is temporarily suspended."
├─ Role mismatch → "The selected role does not match your registered role."
└─ All checks pass → Session created → MainApp dashboard
```

---

## How to Use

- **Login:** `admin` / `admin123`, role: `Administrator personnel`
- **Navigate:** Use the dark navy sidebar to switch modules
- **Admin only:** Personnel Administration, Violation & Fine Management, Audit Logs
- **PDF:** Digital T.O.P. Generation → Save → opens a printable A4 PDF
- **Exit:** Click **Sign out** at the bottom of the sidebar

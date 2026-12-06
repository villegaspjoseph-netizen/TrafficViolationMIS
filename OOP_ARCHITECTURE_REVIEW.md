# TVMIS - OOP Architecture Review Document

## Overview

The Traffic Violation Management Information System (TVMIS) has been refactored to apply all four pillars of Object-Oriented Programming (OOP):

1. **Encapsulation** - Data hiding with validated accessors
2. **Inheritance** - Shared base classes for DAOs and models
3. **Polymorphism** - Interface-based programming for interchangeable implementations
4. **Abstraction** - Service layer interfaces hide implementation details

---

## 1. ENCAPSULATION

### What it is
Hiding internal state and requiring all access through public methods with validation.

### Implementation
All model classes use **private fields** with public getters/setters:

```java
public class Violator {
    private String licenseNumber;  // private - not directly accessible
    
    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber == null ? "" : licenseNumber.trim().toUpperCase();
    }
    public String getLicenseNumber() { return licenseNumber; }
}
```

### Benefits
- Prevents invalid data from entering the domain (null checks, trimming, uppercase normalization)
- Centralizes validation logic in one place
- Allows changing internal representation without breaking callers

### Files
- `src/tvmis_villegas/model/*.java` - All 10 model classes with encapsulated fields
- `src/tvmis_villegas/db/DbConfig.java` - Encapsulated database credentials

---

## 2. INHERITANCE

### What it is
Creating new classes based on existing ones to reuse code and establish is-a relationships.

### Implementation
**GenericDao** - Abstract base class for all data access objects:

```java
public abstract class GenericDao<T, ID> {
    protected Connection conn() throws SQLException {
        return DatabaseConnection.getConnection();
    }
    protected void close(AutoCloseable... resources) { ... }
    public abstract List<T> findAll();
    public abstract T findById(ID id);
    public abstract boolean save(T entity);
    public abstract boolean update(T entity);
    public abstract boolean delete(ID id);
}
```

All DAO implementations extend `GenericDao`:

```java
public class ViolatorDaoImpl extends GenericDao<Violator, Integer> implements ViolatorDao
public class VehicleDaoImpl extends GenericDao<Vehicle, Integer> implements VehicleDao
```

### Benefits
- Eliminates code duplication (connection handling, resource cleanup)
- Enforces consistent DAO contract across all data access classes
- Single point of change for database connection logic

### Files
- `dao/GenericDao.java` - Abstract base class
- `dao/*DaoImpl.java` - All DAO implementations extend GenericDao

---

## 3. POLYMORPHISM

### What it is
Ability of different classes to be treated as instances of the same interface/type.

### Implementation
**Interface-based programming** - UI code depends on interfaces, not concrete classes:

```java
// UI code depends on interface, not implementation
ViolatorService service = ServiceFactory.getViolatorService();
List<Violator> violators = service.findAll();  // Works with any ViolatorService impl
```

Multiple implementations possible:

```java
// Could swap with mock implementation for testing
ViolatorService mock = new MockViolatorService();  // Implements ViolatorService
```

### Benefits
- Easy to swap implementations (e.g., for testing with mocks)
- UI code doesn't need to know which database or implementation is used
- Supports open/closed principle - extend without modifying

### Files
- `service/*.java` - All service interfaces
- `service/*Impl.java` - All service implementations
- `dao/*Dao.java` - All DAO interfaces

---

## 4. ABSTRACTION

### What it is
Hiding implementation details and showing only essential features.

### Implementation
**Service Layer** - Business logic layer between UI and DAO:

```java
public interface ViolatorService {
    List<Violator> findAll();
    Violator findById(int id);
    boolean save(String fullName, String licenseNumber, String address, String contactNumber);
    boolean deactivate(int id);
}
```

UI panels call service methods, not DAO methods directly:

```java
// Before (tightly coupled to DAO)
new ViolatorDAO().listAll();

// After (abstracted through service)
ServiceFactory.getViolatorService().findAll();
```

### Benefits
- UI doesn't know about SQL, JDBC, or database schema
- Business logic (validation, business rules) lives in services, not UI
- Easy to change data access strategy without touching UI

### Files
- `service/*.java` - Service interfaces (abstraction boundary)
- `service/*Impl.java` - Service implementations
- `service/ServiceFactory.java` - Centralized service creation

---

## 5. ARCHITECTURE LAYERS

```
┌─────────────────────────────────────┐
│         UI Layer (Swing)            │
│  MainApp, DashboardPanel, Login,    │
│  ViolatorsPanel, etc.               │
└─────────────────────────────────────┘
                    │
                    ▼
┌─────────────────────────────────────┐
│       Service Layer                 │
│  ViolatorService, VehicleService,   │
│  ViolationService, etc.             │
│  (Business logic + validation)      │
└─────────────────────────────────────┘
                    │
                    ▼
┌─────────────────────────────────────┐
│       DAO Layer                     │
│  ViolatorDaoImpl, VehicleDaoImpl,   │
│  ViolationDaoImpl, etc.             │
│  (JDBC + SQL)                       │
└─────────────────────────────────────┘
                    │
                    ▼
┌─────────────────────────────────────┐
│       Database (MySQL)              │
│  lto_system database                │
└─────────────────────────────────────┘
```

---

## 6. DATABASE SCHEMA

### Tables (12 total)

| Table | Description |
|-------|-------------|
| `roles` | User roles (Administrator, LTO Field Officer, etc.) |
| `personnel` | System personnel records |
| `users` | Authentication accounts linked to personnel |
| `violators` | Traffic violator information |
| `vehicles` | Vehicle records linked to violators |
| `violation_types` | Violation definitions with fine amounts |
| `violations` | Recorded traffic violations |
| `payments` | Fine payment transactions |
| `archives` | Archived violation records |
| `activity_logs` | System audit trail |
| `top_permits` | Digital Temporary Operator's Permit records |
| `top_violations` | Violation details for TOP permits |

### Default Credentials
- **Username:** `admin`
- **Password:** `admin123`
- **Role:** Administrator

---

## 7. DEBUGGING GUIDE

### Common Issues & Solutions

#### 1. "Access denied for user 'root'@'localhost'"
**Cause:** MySQL root password mismatch
**Fix:** Update `DatabaseConnection.PASSWORD` or `DbConfig.localDefaults()` with correct password

#### 2. "Table 'lto_system.tablename' doesn't exist"
**Cause:** Database schema not loaded
**Fix:** Run `db/tvmis_schema.sql` in MySQL:
```bash
mysql -u root -p < db/tvmis_schema.sql
```

#### 3. "ClassNotFoundException: com.mysql.cj.jdbc.Driver"
**Cause:** MySQL JDBC driver not in classpath
**Fix:** Ensure `lib/mysql-connector-j-8.4.0.jar` is in classpath

#### 4. "No suitable driver found"
**Cause:** JDBC driver not loaded
**Fix:** `DatabaseConnection.getConnection()` calls `Class.forName("com.mysql.cj.jdbc.Driver")`

#### 5. "Default admin not found / Cannot login"
**Cause:** Database not seeded
**Fix:** `DatabaseConnection.bootstrapDefaultAdmin()` runs automatically on app start

---

## 8. TESTING PROCEDURES

### Module Tests

| # | Module | Test Case | Expected Result |
|---|--------|-----------|-----------------|
| 1 | Login | `admin` / `admin123` | Dashboard opens |
| 2 | Login | Wrong password | Error message |
| 3 | Login | Empty fields | Validation error |
| 4 | Violators | Add new violator | Appears in table |
| 5 | Violators | Duplicate license | Error message |
| 6 | Violations | Record violation | Status = UNPAID |
| 7 | Payments | Process payment | Status = PAID |
| 8 | Payments | Double payment | Blocked |
| 9 | Dashboard | Stat cards update | Dynamic counts |
| 10 | Digital TOP | Save TOP form | Record saved |
| 11 | Digital TOP Records | Search violations | Filtered results |
| 12 | Archives | Archive violation | Moved to archives |

### Manual Test Steps
1. Start MySQL server
2. Load schema: `mysql -u root < db/tvmis_schema.sql`
3. Run app: `java -cp "build;lib/*" tvmis_villegas.TVMIS_villegas`
4. Login as `admin` / `admin123`
5. Test each module per table above

---

## 9. EXTENSION GUIDE

### Adding a New Module

1. **Create Model** - `src/tvmis_villegas/model/EntityName.java` with private fields + validated setters
2. **Create DAO Interface** - `dao/EntityNameDao.java`
3. **Create DAO Impl** - `dao/EntityNameDaoImpl.java` extends `GenericDao`
4. **Create Service Interface** - `service/EntityNameService.java`
5. **Create Service Impl** - `service/EntityNameServiceImpl.java`
6. **Register in ServiceFactory** - Add field, init, and getter
7. **Create UI Panel** - `ui/EntityNamePanel.java` using service
8. **Register in MainApp** - Add nav item, register panel, add permission

### Example: Adding a "FineConfig" Module

```java
// 1. Model
public class FineConfig { private int id; private String code; private double amount; ... }

// 2. DAO Interface
public interface FineConfigDao { List<FineConfig> findAll(); boolean save(FineConfig f); ... }

// 3. DAO Impl extends GenericDao<FineConfig, Integer>

// 4. Service Interface
public interface FineConfigService { ... }

// 5. Service Impl implements FineConfigService

// 6. Add to ServiceFactory

// 7. Create FineConfigPanel using service

// 8. Add nav item in MainApp
```

---

## 10. SECURITY CONSIDERATIONS

- **Passwords:** SHA-256 salted hashing (never plain text)
- **SQL Injection:** All queries use `PreparedStatement` with parameters
- **Role-Based Access:** Sidebar modules hidden based on user role
- **Input Validation:** All setters validate input (null checks, trimming)
- **Password Visibility:** Show/hide toggle on login form
- **Session Management:** Singleton Session tracks logged-in user

---

## 11. BUILD & RUN

```bash
# Compile
javac -Xlint:unchecked -source 17 -target 17 -encoding UTF-8 \
  -cp "lib/mysql-connector-j-8.4.0.jar;lib/flatlaf-3.3.jar" \
  -d build $(find src -name "*.java") $(find dao -name "*.java") $(find service -name "*.java")

# Run
java -cp "build;lib/mysql-connector-j-8.4.0.jar;lib/flatlaf-3.3.jar" \
  tvmis_villegas.TVMIS_villegas
```

---

## 12. FILE INVENTORY

### Source Files (37 total)
- `src/tvmis_villegas/*.java` - Entry point (1)
- `src/tvmis_villegas/ui/*.java` - 12 UI panels
- `src/tvmis_villegas/model/*.java` - 10 domain models
- `src/tvmis_villegas/db/*.java` - 2 database classes
- `src/tvmis_villegas/security/*.java` - 1 password hasher

### DAO Layer (18 files)
- `dao/*.java` - 10 DAO interfaces + 10 DAO implementations

### Service Layer (12 files)
- `service/*.java` - 11 service interfaces + implementations + factory

### Configuration
- `db/tvmis_schema.sql` - Database schema
- `lib/mysql-connector-j-8.4.0.jar` - JDBC driver
- `lib/flatlaf-3.3.jar` - UI look and feel
- `nbproject/project.properties` - NetBeans project config

---

## 13. CREDITS

Built as a complete Object-Oriented Programming demonstration applying all four pillars:
- Encapsulation, Inheritance, Polymorphism, Abstraction

**TVMIS - Traffic Violation Management Information System**
**LTO (Land Transportation Office) - Philippines**
package tvmis_villegas.region;

import java.sql.Connection;
import java.sql.Statement;
import tvmis_villegas.db.DatabaseConnection;

/**
 * Applies the final TVMIS schema additions:
 *   - settlement_status / settlement_verified_at / settlement_verified_by
 *     on top_permits (ISSUED / SETTLED / ARCHIVED / CANCELLED / VOIDED)
 *   - office_branch / district on violations (Region XI tracking)
 *   - LTO REGIONAL PERSONNEL role
 *
 * Idempotent — safe to run multiple times.
 */
public class SettlementMigration {

    public static void ensure() throws Exception {
        Connection c = DatabaseConnection.getConnection();
        try (Statement s = c.createStatement()) {

            // --- top_permits: settlement tracking columns ---
            try {
                s.executeUpdate("ALTER TABLE top_permits ADD COLUMN settlement_status ENUM('ISSUED','SETTLED','ARCHIVED','CANCELLED','VOIDED') DEFAULT 'ISSUED'");
                System.out.println("Added top_permits.settlement_status");
            } catch (Exception e) {
                System.out.println("top_permits.settlement_status already exists: " + e.getMessage());
            }
            try {
                s.executeUpdate("ALTER TABLE top_permits ADD COLUMN settlement_verified_at DATETIME DEFAULT NULL");
                System.out.println("Added top_permits.settlement_verified_at");
            } catch (Exception e) {
                System.out.println("top_permits.settlement_verified_at already exists: " + e.getMessage());
            }
            try {
                s.executeUpdate("ALTER TABLE top_permits ADD COLUMN settlement_verified_by INT DEFAULT NULL");
                System.out.println("Added top_permits.settlement_verified_by");
            } catch (Exception e) {
                System.out.println("top_permits.settlement_verified_by already exists: " + e.getMessage());
            }

            // --- violations: Region XI tracking columns ---
            try {
                s.executeUpdate("ALTER TABLE violations ADD COLUMN office_branch VARCHAR(100)");
                System.out.println("Added violations.office_branch");
            } catch (Exception e) {
                System.out.println("violations.office_branch already exists: " + e.getMessage());
            }
            try {
                s.executeUpdate("ALTER TABLE violations ADD COLUMN district VARCHAR(100)");
                System.out.println("Added violations.district");
            } catch (Exception e) {
                System.out.println("violations.district already exists: " + e.getMessage());
            }

            // --- roles: add LTO REGIONAL PERSONNEL ---
            try {
                s.executeUpdate("INSERT INTO roles (role_name, description) VALUES ('LTO REGIONAL PERSONNEL', 'Access records per assigned permissions; manage assigned administrative functions')");
                System.out.println("Added role: LTO REGIONAL PERSONNEL");
            } catch (Exception e) {
                System.out.println("Role LTO REGIONAL PERSONNEL already exists: " + e.getMessage());
            }
        }
        System.out.println("SettlementMigration complete.");
    }

    public static void main(String[] a) throws Exception {
        ensure();
    }
}

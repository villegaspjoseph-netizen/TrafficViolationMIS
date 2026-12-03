package tvmis_villegas.region;

import java.sql.Connection;
import java.sql.Statement;
import tvmis_villegas.db.DatabaseConnection;

/**
 * Applies the final TVMIS schema additions per the complete system prompt:
 *   - violation_fines table (offense-level fines: First/Second/Third or Fixed)
 *   - top_permits.settlement_status updated to include DRAFT status
 * Idempotent — safe to run multiple times.
 */
public class SystemPromptMigration {

    public static void ensure() throws Exception {
        Connection c = DatabaseConnection.getConnection();
        try (Statement s = c.createStatement()) {

            // --- violation_fines table: offense-level fine schedule ---
            try {
                s.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS violation_fines (" +
                    "  fine_id INT AUTO_INCREMENT PRIMARY KEY," +
                    "  violation_type_id INT NOT NULL UNIQUE," +
                    "  first_offense_fine DECIMAL(10,2) NULL," +
                    "  second_offense_fine DECIMAL(10,2) NULL," +
                    "  third_offense_fine DECIMAL(10,2) NULL," +
                    "  fixed_fine DECIMAL(10,2) NULL," +
                    "  effective_date DATE NOT NULL," +
                    "  is_active TINYINT(1) DEFAULT 1," +
                    "  CONSTRAINT fk_violation_fines_type FOREIGN KEY (violation_type_id) " +
                    "    REFERENCES violation_types(violation_type_id)" +
                    ") ENGINE=InnoDB");
                System.out.println("Created violation_fines table");
            } catch (Exception e) {
                System.out.println("violation_fines table already exists: " + e.getMessage());
            }

            // --- top_permits: update settlement_status to include DRAFT ---
            // MySQL ENUM alteration — drop and recreate column if needed
            try {
                s.executeUpdate(
                    "ALTER TABLE top_permits MODIFY COLUMN settlement_status " +
                    "ENUM('DRAFT','ISSUED','SETTLED','ARCHIVED','CANCELLED','VOIDED') DEFAULT 'DRAFT'");
                System.out.println("Updated top_permits.settlement_status to include DRAFT");
            } catch (Exception e) {
                System.out.println("top_permits.settlement_status update: " + e.getMessage());
            }

            // --- settlement_verifications table ---
            try {
                s.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS settlement_verifications (" +
                    "  verification_id INT AUTO_INCREMENT PRIMARY KEY," +
                    "  top_permit_id INT NOT NULL UNIQUE," +
                    "  verified_by INT NOT NULL," +
                    "  verified_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
                    "  verification_remarks VARCHAR(255)," +
                    "  CONSTRAINT fk_settlement_verifications_permit FOREIGN KEY (top_permit_id) " +
                    "    REFERENCES top_permits(top_permit_id)," +
                    "  CONSTRAINT fk_settlement_verifications_personnel FOREIGN KEY (verified_by) " +
                    "    REFERENCES personnel(personnel_id)" +
                    ") ENGINE=InnoDB");
                System.out.println("Created settlement_verifications table");
            } catch (Exception e) {
                System.out.println("settlement_verifications table already exists: " + e.getMessage());
            }

            // --- indexes ---
            try {
                s.executeUpdate("CREATE INDEX idx_violation_fines_type ON violation_fines(violation_type_id)");
            } catch (Exception ignored) {}
            try {
                s.executeUpdate("CREATE INDEX idx_settlement_verifications_permit ON settlement_verifications(top_permit_id)");
            } catch (Exception ignored) {}
        }
        System.out.println("SystemPromptMigration complete.");
    }

    public static void main(String[] a) throws Exception {
        ensure();
    }
}

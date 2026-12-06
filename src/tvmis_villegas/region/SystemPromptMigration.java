package tvmis_villegas.region;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import tvmis_villegas.db.DatabaseConnection;

/**
 * Idempotent schema migration for TVMIS Region XI.
 * Ensures all normalized tables, foreign keys, fine schedules, T.O.P. links,
 * archives, and audit log structures exist without losing existing data.
 */
public class SystemPromptMigration {

    public static void ensure() throws Exception {
        ensure(DatabaseConnection.getConnection());
    }

    public static synchronized void ensure(Connection c) throws SQLException {
        boolean autoCommit = c.getAutoCommit();
        try {
            c.setAutoCommit(true);
            try (Statement s = c.createStatement()) {

                // 1. lto_offices extra metadata (office_code, district, office_address)
                addColumnIfMissing(c, "lto_offices", "office_code", "VARCHAR(20) NULL");
                addColumnIfMissing(c, "lto_offices", "district", "VARCHAR(100) NULL");
                addColumnIfMissing(c, "lto_offices", "office_address", "VARCHAR(255) NULL");
                seedOfficeMetadata(c);

                // 2. violation_types legal_reference
                addColumnIfMissing(c, "violation_types", "legal_reference", "VARCHAR(150) NULL");
                addColumnIfMissing(c, "violation_types", "effective_date", "DATE NULL");

                // 3. violation_fines table
                s.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS violation_fines (" +
                    "  fine_id INT AUTO_INCREMENT PRIMARY KEY," +
                    "  violation_type_id INT NOT NULL UNIQUE," +
                    "  first_offense_fine DECIMAL(10,2) NULL," +
                    "  second_offense_fine DECIMAL(10,2) NULL," +
                    "  third_offense_fine DECIMAL(10,2) NULL," +
                    "  fixed_fine DECIMAL(10,2) NULL," +
                    "  legal_reference VARCHAR(150) NULL," +
                    "  repeat_period_months INT NOT NULL DEFAULT 12," +
                    "  effective_date DATE NOT NULL," +
                    "  is_active TINYINT(1) DEFAULT 1," +
                    "  CONSTRAINT fk_violation_fines_type FOREIGN KEY (violation_type_id) " +
                    "    REFERENCES violation_types(violation_type_id)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
                addColumnIfMissing(c, "violation_fines", "legal_reference", "VARCHAR(150) NULL");
                addColumnIfMissing(c, "violation_fines", "repeat_period_months", "INT NOT NULL DEFAULT 12");

                // 4. fine_schedule_history (preserves audit trail of schedule changes)
                s.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS fine_schedule_history (" +
                    "  history_id INT AUTO_INCREMENT PRIMARY KEY," +
                    "  violation_type_id INT NOT NULL," +
                    "  first_offense_fine DECIMAL(10,2) NULL," +
                    "  second_offense_fine DECIMAL(10,2) NULL," +
                    "  third_offense_fine DECIMAL(10,2) NULL," +
                    "  fixed_fine DECIMAL(10,2) NULL," +
                    "  legal_reference VARCHAR(150) NULL," +
                    "  effective_date DATE NOT NULL," +
                    "  changed_by INT NULL," +
                    "  changed_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
                    "  CONSTRAINT fk_fine_history_type FOREIGN KEY (violation_type_id) " +
                    "    REFERENCES violation_types(violation_type_id)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

                // 5. violations tracking columns (offense_number, office_id, record_status)
                addColumnIfMissing(c, "violations", "offense_number", "INT NOT NULL DEFAULT 1");
                addColumnIfMissing(c, "violations", "office_id", "INT NULL");
                addColumnIfMissing(c, "violations", "record_status",
                    "ENUM('ACTIVE','SETTLED','ARCHIVED','CANCELLED') NOT NULL DEFAULT 'ACTIVE'");
                backfillViolations(c);

                // 6. top_permits settlement_status
                try {
                    s.executeUpdate(
                        "ALTER TABLE top_permits MODIFY COLUMN settlement_status " +
                        "ENUM('DRAFT','ISSUED','SETTLED','ARCHIVED','CANCELLED','VOIDED') DEFAULT 'ISSUED'");
                } catch (SQLException ignored) {}

                // 7. top_records columns linking top_permits <-> violations cleanly
                addColumnIfMissing(c, "top_records", "top_permit_id", "INT NULL");
                addColumnIfMissing(c, "top_records", "document_path", "VARCHAR(255) NULL");
                addColumnIfMissing(c, "top_records", "top_status",
                    "ENUM('ISSUED','SETTLED','ARCHIVED','CANCELLED','VOIDED') NOT NULL DEFAULT 'ISSUED'");

                // 8. top_violations (mirrors schema for compatibility)
                s.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS top_violations (" +
                    "  top_violation_id INT AUTO_INCREMENT PRIMARY KEY," +
                    "  top_permit_id INT NOT NULL," +
                    "  violation_id INT NULL," +
                    "  violation_category VARCHAR(20)," +
                    "  violation_code VARCHAR(20)," +
                    "  violation_desc VARCHAR(255) NOT NULL," +
                    "  is_other TINYINT(1) DEFAULT 0," +
                    "  CONSTRAINT fk_top_violations_permit FOREIGN KEY (top_permit_id) " +
                    "    REFERENCES top_permits(top_permit_id) ON DELETE CASCADE" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

                // 9. archives table (must exist in live DB!)
                s.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS archives (" +
                    "  archive_id INT AUTO_INCREMENT PRIMARY KEY," +
                    "  violation_id INT NOT NULL UNIQUE," +
                    "  archived_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
                    "  archived_by INT NULL," +
                    "  reason VARCHAR(255)," +
                    "  archive_status ENUM('ARCHIVED','RESTORED') NOT NULL DEFAULT 'ARCHIVED'," +
                    "  restored_at DATETIME NULL," +
                    "  restored_by INT NULL," +
                    "  CONSTRAINT fk_archives_violation FOREIGN KEY (violation_id) " +
                    "    REFERENCES violations(violation_id)," +
                    "  CONSTRAINT fk_archives_archived_by FOREIGN KEY (archived_by) " +
                    "    REFERENCES personnel(personnel_id)," +
                    "  CONSTRAINT fk_archives_restored_by FOREIGN KEY (restored_by) " +
                    "    REFERENCES personnel(personnel_id)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
                addColumnIfMissing(c, "archives", "archive_status",
                    "ENUM('ARCHIVED','RESTORED') NOT NULL DEFAULT 'ARCHIVED'");

                // 10. settlement_verifications table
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
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

                // 11. Ensure LTO REGIONAL PERSONNEL role exists
                try {
                    s.executeUpdate(
                        "INSERT IGNORE INTO roles (role_name, description) VALUES " +
                        "('LTO REGIONAL PERSONNEL', 'Access records per assigned permissions; manage assigned administrative functions')");
                } catch (SQLException ignored) {}

                // 12. Seed official LTO Region XI fine schedules if missing
                seedDefaultFines(c);

                // 13. Indexes
                createIndexIfMissing(c, "violation_fines", "idx_violation_fines_type", "violation_type_id");
                createIndexIfMissing(c, "settlement_verifications", "idx_settlement_verifications_permit", "top_permit_id");
                createIndexIfMissing(c, "violations", "idx_violations_record_status", "record_status");
                createIndexIfMissing(c, "violations", "idx_violations_office", "office_id");
                createIndexIfMissing(c, "top_records", "uq_top_records_violation", "violation_id", true);
            }
        } finally {
            try {
                c.setAutoCommit(autoCommit);
            } catch (SQLException ignored) {}
        }
    }

    private static void seedOfficeMetadata(Connection c) throws SQLException {
        String[][] offices = {
            {"LTO Davao City North",             "R11-DCN", "1st Congressional District", "Buhangin, Davao City"},
            {"LTO Davao City South",             "R11-DCS", "2nd/3rd Congressional District", "Quimpo Blvd., Ecoland, Davao City"},
            {"LTO Digos District Office",        "R11-DIG", "Davao del Sur District", "Digos City, Davao del Sur"},
            {"LTO Davao de Oro District Office", "R11-DDO", "Davao de Oro District", "Nabunturan, Davao de Oro"},
            {"LTO Tagum District Office",        "R11-TAG", "Davao del Norte District 1", "Tagum City, Davao del Norte"},
            {"LTO Panabo District Office",       "R11-PAN", "Davao del Norte District 2", "Panabo City, Davao del Norte"},
            {"LTO Samal District Office",        "R11-SAM", "Davao del Norte Island District", "Island Garden City of Samal"},
            {"LTO Malita District Office",       "R11-MAL", "Davao Occidental District", "Malita, Davao Occidental"},
            {"LTO Mati District Office",         "R11-MAT", "Davao Oriental District", "Mati City, Davao Oriental"}
        };
        String sql = "UPDATE lto_offices SET office_code = COALESCE(office_code, ?), " +
                     "district = COALESCE(district, ?), office_address = COALESCE(office_address, ?) " +
                     "WHERE office_name = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (String[] o : offices) {
                ps.setString(1, o[1]);
                ps.setString(2, o[2]);
                ps.setString(3, o[3]);
                ps.setString(4, o[0]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void backfillViolations(Connection c) throws SQLException {
        try (Statement s = c.createStatement()) {
            // Fill office_branch from employees/lto_offices or personnel where null
            s.executeUpdate(
                "UPDATE violations v " +
                "LEFT JOIN personnel p ON p.personnel_id = v.personnel_id " +
                "LEFT JOIN employees e ON e.personnel_id = p.personnel_id " +
                "LEFT JOIN lto_offices o ON o.office_id = e.office_id " +
                "SET v.office_id = COALESCE(v.office_id, o.office_id), " +
                "    v.office_branch = COALESCE(v.office_branch, o.office_name, p.office_branch, 'LTO Region XI'), " +
                "    v.district = COALESCE(v.district, o.district, o.province, 'Davao Region') " +
                "WHERE v.office_id IS NULL OR v.office_branch IS NULL");
            s.executeUpdate(
                "UPDATE violations SET record_status = 'SETTLED' " +
                "WHERE payment_status = 'PAID' AND record_status = 'ACTIVE'");
        } catch (SQLException ignored) {}
    }

    private static void seedDefaultFines(Connection c) throws SQLException {
        // [code, first, second, third, fixed, legal_reference]
        Object[][] defaults = {
            {"LTO-01", 3000.00, 3000.00, 3000.00, 3000.00, "JAO 2014-01 Sec. I-a (RA 4136)"},
            {"LTO-02", 2000.00, 3000.00, 10000.00, null,   "JAO 2014-01 Sec. I-e (Reckless Driving)"},
            {"LTO-03", 1500.00, 3000.00, 5000.00,  null,   "RA 10054 / JAO 2014-01 Sec. I-j (Helmet Act)"},
            {"LTO-04", null,    null,    null,    10000.00,"JAO 2014-01 Sec. II-a (Unregistered MV)"},
            {"LTO-05", 1000.00, 1000.00, 1000.00, 1000.00, "JAO 2014-01 Sec. I-l (Traffic Signs)"},
            {"LTO-06", 1000.00, 1000.00, 1000.00, 1000.00, "JAO 2014-01 Sec. I-l (Illegal Parking)"},
            {"LTO-07", 1000.00, 2000.00, 5000.00,  null,   "RA 8750 / JAO 2014-01 Sec. I-h (Seatbelt Law)"},
            {"LTO-08", null,    null,    null,    6000.00, "JAO 2014-01 Sec. IV (Colorum Operation)"},
            {"LTO-09", 1000.00, 1000.00, 1000.00, 1000.00, "JAO 2014-01 Sec. II-e (Failure to Carry OR/CR)"}
        };

        String findSql = "SELECT violation_type_id, fine_amount FROM violation_types WHERE violation_code = ?";
        String updTypeSql = "UPDATE violation_types SET legal_reference = COALESCE(legal_reference, ?), " +
                            "effective_date = COALESCE(effective_date, '2014-06-19') WHERE violation_type_id = ?";
        String insFineSql = "INSERT IGNORE INTO violation_fines " +
                            "(violation_type_id, first_offense_fine, second_offense_fine, third_offense_fine, fixed_fine, legal_reference, repeat_period_months, effective_date, is_active) " +
                            "VALUES (?, ?, ?, ?, ?, ?, 12, '2014-06-19', 1)";

        for (Object[] row : defaults) {
            String code = (String) row[0];
            try (PreparedStatement ps = c.prepareStatement(findSql)) {
                ps.setString(1, code);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) continue;
                    int typeId = rs.getInt("violation_type_id");
                    String ref = (String) row[5];

                    try (PreparedStatement ut = c.prepareStatement(updTypeSql)) {
                        ut.setString(1, ref);
                        ut.setInt(2, typeId);
                        ut.executeUpdate();
                    }
                    try (PreparedStatement inf = c.prepareStatement(insFineSql)) {
                        inf.setInt(1, typeId);
                        setNullableDouble(inf, 2, (Double) row[1]);
                        setNullableDouble(inf, 3, (Double) row[2]);
                        setNullableDouble(inf, 4, (Double) row[3]);
                        setNullableDouble(inf, 5, (Double) row[4]);
                        inf.setString(6, ref);
                        inf.executeUpdate();
                    }
                }
            }
        }

        // For any custom violation types created by admin without a violation_fines row yet:
        String missingSql = "INSERT IGNORE INTO violation_fines " +
            "(violation_type_id, fixed_fine, legal_reference, repeat_period_months, effective_date, is_active) " +
            "SELECT vt.violation_type_id, vt.fine_amount, COALESCE(vt.legal_reference, 'LTO Region XI Schedule'), 12, COALESCE(vt.effective_date, CURDATE()), vt.is_active " +
            "FROM violation_types vt LEFT JOIN violation_fines vf ON vf.violation_type_id = vt.violation_type_id " +
            "WHERE vf.fine_id IS NULL";
        try (Statement s = c.createStatement()) {
            s.executeUpdate(missingSql);
        }
    }

    private static void setNullableDouble(PreparedStatement ps, int idx, Double val) throws SQLException {
        if (val == null) ps.setNull(idx, java.sql.Types.DECIMAL);
        else ps.setDouble(idx, val);
    }

    private static void addColumnIfMissing(Connection c, String table, String column, String def) throws SQLException {
        if (columnExists(c, table, column)) return;
        try (Statement s = c.createStatement()) {
            s.executeUpdate("ALTER TABLE `" + table + "` ADD COLUMN `" + column + "` " + def);
        }
    }

    private static boolean columnExists(Connection c, String table, String column) throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.columns " +
                     "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, table);
            ps.setString(2, column);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static void createIndexIfMissing(Connection c, String table, String idxName, String col) {
        createIndexIfMissing(c, table, idxName, col, false);
    }

    private static void createIndexIfMissing(Connection c, String table, String idxName, String col, boolean unique) {
        String sql = "SELECT COUNT(*) FROM information_schema.statistics " +
                     "WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, table);
            ps.setString(2, idxName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) return;
            }
            try (Statement s = c.createStatement()) {
                String kw = unique ? "UNIQUE INDEX" : "INDEX";
                s.executeUpdate("CREATE " + kw + " `" + idxName + "` ON `" + table + "` (`" + col + "`)");
            }
        } catch (SQLException ignored) {}
    }

    public static void main(String[] a) throws Exception {
        ensure();
        System.out.println("SystemPromptMigration complete.");
    }
}

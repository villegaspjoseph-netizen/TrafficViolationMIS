import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.dao.ViolationDao;
import tvmis_villegas.dao.ViolationSummary;
import tvmis_villegas.model.Violation;
import tvmis_villegas.service.ViolationServiceImpl;

/** Offline unit tests for ViolationServiceImpl using an in-memory stub DAO. */
public class ViolationServiceImplTest {

    static class StubDao implements ViolationDao {
        private final List<Violation> rows = new ArrayList<>();
        private int nextId = 1;

        @Override public List<Violation> findAll() { return new ArrayList<>(rows); }
        @Override public Violation findById(Integer id) {
            for (Violation v : rows) if (v.getViolationId() == id) return v;
            return null;
        }
        @Override public List<Violation> findUnpaid() {
            List<Violation> out = new ArrayList<>();
            for (Violation v : rows) if ("UNPAID".equals(v.getPaymentStatus())) out.add(v);
            return out;
        }
        @Override public List<Violation> search(String keyword) { return findAll(); }
        @Override public int countPriorViolations(int violatorId, int violationTypeId) { return 0; }
        @Override public Double getApplicableFine(int violationTypeId, int offenseNumber) { return null; }
        @Override public List<ViolationSummary> findAllWithDetails() { return new ArrayList<>(); }
        @Override public List<ViolationSummary> searchWithDetails(String keyword) { return new ArrayList<>(); }
        @Override public boolean save(Violation v) {
            if (v.getViolationId() == 0) v.setViolationId(nextId++);
            rows.add(v);
            return true;
        }
        @Override public boolean update(Violation v) {
            for (int i = 0; i < rows.size(); i++) {
                if (rows.get(i).getViolationId() == v.getViolationId()) {
                    rows.set(i, v);
                    return true;
                }
            }
            return false;
        }
        @Override public boolean setPaymentStatus(int violationId, String status) {
            for (Violation v : rows) {
                if (v.getViolationId() == violationId) {
                    v.setPaymentStatus(status);
                    return true;
                }
            }
            return false;
        }
        @Override public boolean isPaid(int violationId) {
            for (Violation v : rows) {
                if (v.getViolationId() == violationId) return "PAID".equals(v.getPaymentStatus());
            }
            return false;
        }
        @Override public boolean delete(Integer id) {
            return rows.removeIf(v -> v.getViolationId() == id);
        }
        @Override public void logActivity(int personnelId, String action, String tableName,
                                          int recordId, String oldValues, String newValues) {}

        @Override
        public boolean setArchivedStatus(int violationId, String status) {
            throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
        }

        @Override
        public int getArchivedViolationsCount() {
            throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
        }

        @Override
        public String getFineLegalReference(int violationTypeId) {
            throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
        }

        @Override
        public List<ViolationSummary> filterWithDetails(String keyword, Timestamp fromDate, Timestamp toDate, String violationTypeDesc, String officeName, Integer personnelId, String status) {
            throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
        }

        @Override
        public boolean hasLinkedTopOrArchive(int violationId) {
            throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
        }

        @Override
        public boolean delete(int id) {
            throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
        }

        @Override
        public Violation getById(int id) {
            throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
        }

        @Override
        public List<Violation> getAll() {
            throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
        }
    }

    private static Violation newViolation(int typeId, double fine) {
        Violation v = new Violation();
        v.setViolatorId(7);
        v.setVehicleId(null);
        v.setPersonnelId(3);
        v.setViolationTypeId(typeId);
        v.setViolationDate(new Timestamp(System.currentTimeMillis()));
        v.setViolationLocation("Davao City");
        v.setDescription("Helmet violation");
        v.setFineAmount(fine);
        v.setPaymentStatus("UNPAID");
        return v;
    }

    public static void main(String[] args) {
        ViolationDao dao = new StubDao();
        ViolationServiceImpl service = new ViolationServiceImpl(dao);

        // Save a new violation -> id assigned, unpaid
        boolean saved = service.save(7, null, 3, 1,
                new Timestamp(System.currentTimeMillis()), "Davao City", "Helmet violation", 1500.00);
        assertTrue(saved, "save returns true");
        assertEqual(1, dao.findAll().size(), "one violation stored");
        Violation v = dao.findAll().get(0);
        assertTrue(v.getViolationId() > 0, "violation id assigned on save");
        assertTrue("UNPAID".equals(v.getPaymentStatus()), "new violation is UNPAID");
        assertEqual(1, dao.findUnpaid().size(), "findUnpaid returns the saved violation");
        assertTrue(!dao.isPaid(v.getViolationId()), "isPaid false for unpaid");

        // Mark paid
        assertTrue(service.setPaymentStatus(v.getViolationId(), "PAID"), "setPaymentStatus PAID");
        assertTrue(dao.isPaid(v.getViolationId()), "isPaid true after PAID");
        assertEqual(0, dao.findUnpaid().size(), "findUnpaid empty after payment");

        // Update fine/location
        assertTrue(service.update(v.getViolationId(), 7, null, 3, 1,
                new Timestamp(System.currentTimeMillis()), "Tagum City", "Updated", 2000.00),
                "update returns true");
        Violation updated = dao.findById(v.getViolationId());
        assertEqual("Tagum City", updated.getViolationLocation(), "location updated");
        assertEqual(2000.00, updated.getFineAmount(), "fine updated");

        // Delete
        assertTrue(service.delete(v.getViolationId()), "delete returns true");
        assertEqual(0, dao.findAll().size(), "all violations removed after delete");

        System.out.println("VIOLATION_SERVICE_IMPL_TEST: PASS");
    }

    static void assertEqual(Object expected, Object actual, String msg) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("FAIL: " + msg + " expected=" + expected + " actual=" + actual);
        }
    }

    static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
    }
}

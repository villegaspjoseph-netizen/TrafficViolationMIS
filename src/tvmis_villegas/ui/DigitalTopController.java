package tvmis_villegas.ui;

import java.awt.Component;
import java.io.File;
import java.io.IOException;
import java.util.List;
import tvmis_villegas.dao.ActivityLogDaoImpl;
import tvmis_villegas.dao.DigitalTopDaoImpl;
import tvmis_villegas.dao.TopPermitDaoImpl;
import tvmis_villegas.dao.VehicleDaoImpl;
import tvmis_villegas.dao.ViolationDaoImpl;
import tvmis_villegas.dao.ViolatorDaoImpl;
import tvmis_villegas.dao.ViolationSummary;
import tvmis_villegas.model.DigitalTop;
import tvmis_villegas.service.ActivityLogServiceImpl;
import tvmis_villegas.service.DigitalTopService;
import tvmis_villegas.service.DigitalTopServiceImpl;
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.service.ViolationServiceImpl;
import tvmis_villegas.util.ErrorReporter;

/**
 * Controller for the Digital T.O.P. Generator.
 * Separates business logic (service calls, persistence, PDF export, printing)
 * from UI presentation so the view layer stays thin and testable.
 */
public class DigitalTopController {

    private final DigitalTopService topService = new DigitalTopServiceImpl(
        new DigitalTopDaoImpl(), new TopPermitDaoImpl(), new ViolationDaoImpl(),
        new ViolatorDaoImpl(), new VehicleDaoImpl(),
        new ActivityLogServiceImpl(new ActivityLogDaoImpl()));
    private final ViolationService violationService = new ViolationServiceImpl(new ViolationDaoImpl());

    /** Loads all apprehension records (violation summaries with details). */
    public List<ViolationSummary> loadAllApprehensions() {
        try {
            return violationService.findAllWithDetails();
        } catch (Exception ex) {
            ErrorReporter.unexpected("DigitalTopController.loadAllApprehensions", ex);
            return java.util.Collections.emptyList();
        }
    }

    /** Loads apprehension details for the given violation/apprehension id. */
    public ViolationSummary loadApprehension(int apprehensionId) {
        try {
            return topService.loadApprehensionDetails(apprehensionId);
        } catch (Exception ex) {
            ErrorReporter.unexpected("DigitalTopController.loadApprehension", ex);
            return null;
        }
    }

    /** Generates and saves a Digital T.O.P. for the given apprehension id.
     *  Returns the created {@link DigitalTop} or null on failure. */
    public DigitalTop generateTop(int apprehensionId) {
        try {
            return topService.generateAndSave(apprehensionId);
        } catch (Exception ex) {
            ErrorReporter.unexpected("DigitalTopController.generateTop", ex);
            return null;
        }
    }

    /** Persists the given T.O.P. record (placeholder — save is handled in generateTop). */
    public boolean saveTop(DigitalTop top) {
        return top != null;
    }

    /** Exports the T.O.P. for the given apprehension id to a PDF file. */
    public boolean exportPdf(int apprehensionId, File destination) {
        try {
            topService.exportTopPdf(apprehensionId, destination);
            return true;
        } catch (IOException ex) {
            ErrorReporter.unexpected("DigitalTopController.exportPdf", ex);
            return false;
        }
    }

    /** Previews the next T.O.P. number that would be issued. */
    public String previewNextTopNumber() {
        try {
            return topService.previewNextTopNumber();
        } catch (Exception ex) {
            ErrorReporter.unexpected("DigitalTopController.previewNextTopNumber", ex);
            return "TVMIS-000001";
        }
    }

    /** Checks whether an apprehension already has a T.O.P. issued. */
    public boolean hasExistingTop(int apprehensionId) {
        try {
            return topService.findByApprehensionId(apprehensionId) != null;
        } catch (Exception ex) {
            ErrorReporter.unexpected("DigitalTopController.hasExistingTop", ex);
            return false;
        }
    }

    /** Finds the existing T.O.P. for an apprehension id. */
    public DigitalTop findTopByApprehension(int apprehensionId) {
        try {
            return topService.findByApprehensionId(apprehensionId);
        } catch (Exception ex) {
            ErrorReporter.unexpected("DigitalTopController.findTopByApprehension", ex);
            return null;
        }
    }

    /** Deletes a T.O.P. record by permit id (admin only). */
    public boolean deleteTop(int topPermitId) {
        try {
            return topService.deleteTopRecord(topPermitId);
        } catch (Exception ex) {
            ErrorReporter.unexpected("DigitalTopController.deleteTop", ex);
            return false;
        }
    }

    /** Verifies external settlement (O.R.) for an apprehension. */
    public boolean verifyExternalSettlement(int apprehensionId, String officialReceiptNo) {
        try {
            return topService.verifyExternalSettlement(apprehensionId, officialReceiptNo);
        } catch (Exception ex) {
            ErrorReporter.unexpected("DigitalTopController.verifyExternalSettlement", ex);
            return false;
        }
    }

    /** Helper to safely cast a Component to a DigitalTopGenerator for callbacks. */
    public static DigitalTopGenerator asGenerator(Component c) {
        return c instanceof DigitalTopGenerator ? (DigitalTopGenerator) c : null;
    }
}

package tvmis_villegas.ui;

/**
 * Simple context holder used to pass a selected violation record ID from the
 * Records panel (Panel 3) to the Digital T.O.P. panel (Panel 4) so the permit
 * can be auto-generated without manual re-entry.
 */
public class ViolationContext {

    public static Integer selectedViolationId = null;

    private ViolationContext() {
    }
}

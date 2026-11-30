package tvmis_villegas;

/**
 * Entry point for TVMIS (TrafficViolationMIS).
 * Launches the login form.
 */
public class TVMIS_villegas {

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() -> new login().setVisible(true));
    }
}

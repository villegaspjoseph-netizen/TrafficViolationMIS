package tvmis_villegas.ui;

/**
 * Digital T.O.P. panel — thin wrapper around {@link DigitalTopGenerator}.
 *
 * <p>Kept as a separate class so existing references in {@link MainApp} and
 * elsewhere continue to work (new DigitalTopPanel()). All business logic and
 * presentation live in {@link DigitalTopGenerator} and
 * {@link DigitalTopController}; this class exists only for backward
 * compatibility.</p>
 */
public class DigitalTopPanel extends DigitalTopGenerator {

    private static final long serialVersionUID = 1L;

    public DigitalTopPanel() {
        super();
    }
}

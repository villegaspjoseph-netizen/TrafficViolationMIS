package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.JTabbedPane;

/**
 * Container module for the Traffic Apprehension workflow. Holds three
 * interconnected panels in a tabbed layout:
 *
 * <ul>
 *   <li>Tab 1 — Violator Information (register/select violators)</li>
 *   <li>Tab 2 — Vehicle Information (select violator, manage their vehicles)</li>
 *   <li>Tab 3 — Violation Information (select violator + vehicle, record violation)</li>
 * </ul>
 *
 * <p>All three panels share the same MySQL database. When Panel 1 saves a
 * violator, it calls {@link #refreshViolatorCombos()} so the dependent combos
 * in Panels 2 and 3 are updated automatically. When Panel 3 saves a violation,
 * {@link #notifyViolationSaved()} refreshes the Digital T.O.P. Generator's
 * combo box so the new violation can be selected for T.O.P. issuance.</p>
 */
public class ApprehensionManagementPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ViolatorInformationPanel panelViolator;
    private final VehicleInformationPanel panelVehicle;
    private final ViolationInformationPanel panelViolation;
    private DigitalTopPanel digitalTopPanel;

    public ApprehensionManagementPanel() {
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(0, 0));
        setBorder(new EmptyBorder(0, 0, 0, 0));

        // ---- Header bar ----
        JPanel header = new JPanel(new BorderLayout(0, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));
        JLabel title = new JLabel("Traffic Apprehension Management");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.SLATE_900);
        JLabel subtitle = new JLabel("Register violators, manage their vehicles, and record traffic apprehensions within LTO Region XI.");
        subtitle.setFont(UiKit.F_PAGE_SUB);
        subtitle.setForeground(UiKit.SLATE_500);
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        // ---- Tabbed container ----
        JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP);
        tabs.setFont(UiKit.F_LABEL);
        tabs.setBackground(UiKit.SLATE_100);
        tabs.setBorder(null);

        panelViolator = new ViolatorInformationPanel(this);
        panelVehicle = new VehicleInformationPanel(this);
        panelViolation = new ViolationInformationPanel(this);

        tabs.addTab("Violator Information", null, panelViolator, "Register and manage violators");
        tabs.addTab("Vehicle Information", null, panelVehicle, "Manage vehicles linked to a violator");
        tabs.addTab("Violation Information", null, panelViolation, "Record traffic violations");

        // Style tab headers
        for (int i = 0; i < tabs.getTabCount(); i++) {
            tabs.setIconAt(i, Icons.get(Icons.Kind.ID_CARD, 16, UiKit.SLATE_500));
        }
        tabs.setIconAt(0, Icons.get(Icons.Kind.ID_CARD, 16, UiKit.SLATE_500));
        tabs.setIconAt(1, Icons.get(Icons.Kind.VEHICLE, 16, UiKit.SLATE_500));
        tabs.setIconAt(2, Icons.get(Icons.Kind.VIOLATION, 16, UiKit.SLATE_500));

        JScrollPane scroll = new JScrollPane(tabs);
        scroll.setBorder(null);
        scroll.getViewport().setOpaque(false);
        scroll.setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        add(scroll, BorderLayout.CENTER);
    }

    /**
     * Refreshes the violator selection combo boxes in Panels 2 and 3 so a
     * newly saved violator becomes immediately selectable. Called by Panel 1
     * after a successful save.
     */
    public void refreshViolatorCombos() {
        panelVehicle.refreshViolatorCombo();
        panelViolation.refreshViolatorCombo();
    }

    /** Sets the Digital T.O.P. Generator panel so violation saves can refresh its combo box. */
    public void setDigitalTopPanel(DigitalTopPanel digitalTopPanel) {
        this.digitalTopPanel = digitalTopPanel;
    }

    /** Notifies the Digital T.O.P. Generator that a new violation was saved, so its combo box reloads. */
    public void notifyViolationSaved() {
        if (digitalTopPanel != null) {
            digitalTopPanel.refreshViolationCombo();
        }
    }
}

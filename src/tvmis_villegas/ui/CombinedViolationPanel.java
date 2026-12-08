package tvmis_villegas.ui;

import java.awt.BorderLayout;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.border.EmptyBorder;
import tvmis_villegas.model.Session;

/**
 * Combined violation panel — two tabs in one container.
 *
 * <ul>
 *   <li><b>Violation &amp; Fine Management</b> (administrator only) — maintain the
 *       violation schedule with offense-level fine support. Add/Edit/Delete,
 *       activate/deactivate, and view details all work and write to MySQL plus
 *       the audit log. Per-row action buttons are rendered directly in the
 *       Actions column.
 *   <li><b>Violation Records</b> (all enforcement roles) — view issued traffic
 *       violation citations with search and "show only my issued violations"
 *       filter.
 * </ul>
 *
 * <p>Tab visibility is role-gated: non-administrators see only the Violation
 * Records tab; administrators see both.</p>
 */
public class CombinedViolationPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    public CombinedViolationPanel() {
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(0, 0, 0, 0));

        JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP);
        tabs.setFont(UiKit.F_TITLE);

        boolean isAdmin = Session.getInstance().isAdministrator();

        if (isAdmin) {
            tabs.addTab("Violation & Fine Management",
                new ViolationFineManagementPanel());
        }
        tabs.addTab("Violation Records",
            new ViolationsPanel());

        add(tabs, BorderLayout.CENTER);
    }
}

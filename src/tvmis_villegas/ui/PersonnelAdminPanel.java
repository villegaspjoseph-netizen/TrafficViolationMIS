package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/**
 * Personnel Administration — combined panel for staff management.
 *
 * <p>Three tabs:</p>
 * <ul>
 *   <li><b>Registration Requests</b> — approve/reject new staff registration
 *   requests (PENDING → APPROVED/REJECTED), deactivate ACTIVE accounts,
 *   reactivate SUSPENDED accounts.</li>
 *   <li><b>Staff Records</b> — ongoing account management: add new staff,
 *   edit staff details (name, position, office, contact), deactivate/reactivate
 *   existing accounts.</li>
 *   <li><b>Personnel Records</b> — read-only directory of all LTO Region XI
 *   personnel with address details (province, city/municipality, barangay,
 *   ZIP code), searchable via live search bar. Admin-only.</li>
 * </ul>
 */
public class PersonnelAdminPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final Color NAVY = new Color(11, 31, 51);

    public PersonnelAdminPanel() {
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(0, 0));
        setBorder(new EmptyBorder(0, 0, 0, 0));

        JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP);
        tabs.setFont(UiKit.lato(Font.BOLD, 13f));
        tabs.setBackground(UiKit.SLATE_100);
        tabs.setBorder(null);

        PersonnelApprovalFrame approvalTab = new PersonnelApprovalFrame();
        PersonnelManagementPanel managementTab = new PersonnelManagementPanel();
        PersonnelRecordsPanel recordsTab = new PersonnelRecordsPanel();

        tabs.addTab("Registration Requests", null, approvalTab,
            "Approve or reject new personnel registration requests");
        tabs.addTab("Staff Records", null, managementTab,
            "Add, edit, deactivate, or reactivate staff accounts");
        tabs.addTab("Personnel Records", null, recordsTab,
            "Search and view all personnel records with address details");

        // Style tab headers
        for (int i = 0; i < tabs.getTabCount(); i++) {
            tabs.setIconAt(i, Icons.get(Icons.Kind.ID_CARD, 16, UiKit.SLATE_500));
        }

        add(tabs, BorderLayout.CENTER);
    }
}

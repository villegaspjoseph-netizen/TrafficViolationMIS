package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import tvmis_villegas.model.Personnel;
import tvmis_villegas.model.Session;
import tvmis_villegas.service.PersonnelService;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.ui.UiKit;
import tvmis_villegas.ui.Icons;
import tvmis_villegas.util.ErrorReporter;

/**
 * Personnel Records — read-only view of all LTO Region XI personnel with
 * address details (province, municipality, barangay, ZIP code).
 *
 * <p>Admin-only: gated in {@code MainApp.isAllowed()} for the
 * {@code personneladmin} target. Provides a live search bar and a table
 * listing every personnel record with their address information.</p>
 */
public class PersonnelRecordsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final PersonnelService personnelService = ServiceFactory.getPersonnelService();
    private final SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private JTextField txtSearch;
    private JTable table;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;

    public PersonnelRecordsPanel() {
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // ============ HEADER ============
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(UiKit.SLATE_100);
        header.setBorder(new EmptyBorder(0, 0, 10, 0));

        JLabel title = new JLabel("Personnel Records");
        title.setFont(UiKit.lato(Font.BOLD, 18f));
        title.setForeground(UiKit.TEXT_DARK);
        header.add(title, BorderLayout.WEST);

        JLabel subtitle = new JLabel("All LTO Region XI personnel with address details");
        subtitle.setFont(UiKit.lato(Font.PLAIN, 11f));
        subtitle.setForeground(UiKit.TEXT_MUTED);
        header.add(subtitle, BorderLayout.SOUTH);

        // ============ SEARCH BAR ============
        JPanel searchBar = new JPanel(new BorderLayout(8, 0));
        searchBar.setBackground(UiKit.SLATE_100);
        searchBar.setBorder(new EmptyBorder(0, 0, 6, 0));

        txtSearch = UiKit.field("Search by name, employee number, position, or office...");
        txtSearch.setColumns(30);
        txtSearch.setToolTipText("Search personnel records");

        JButton btnRefresh = UiKit.ghostButton("Refresh");
        btnRefresh.addActionListener(e -> loadTable());

        searchBar.add(txtSearch, BorderLayout.CENTER);
        searchBar.add(btnRefresh, BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout(0, 0));
        top.setBackground(UiKit.SLATE_100);
        top.add(header, BorderLayout.NORTH);
        top.add(searchBar, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        // ============ TABLE ============
        String[] cols = {"ID", "Full Name", "Employee No.", "Position", "Office",
                         "Province", "City / Municipality", "Barangay", "ZIP Code",
                         "Account Status", "Role"};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(model);
        UiKit.styleTable(table);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        JScrollPane scroll = new JScrollPane(table);
        UiKit.styleScroll(scroll);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        // ============ LISTENERS ============
        btnRefresh.addActionListener(e -> loadTable());
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { applyFilter(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { applyFilter(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { applyFilter(); }
        });

        loadTable();
    }

    /** (Re)loads the personnel table from the database. */
    public void loadTable() {
        model.setRowCount(0);
        try {
            List<Personnel> list = personnelService.findAll();
            for (Personnel p : list) {
                model.addRow(new Object[] {
                    p.getPersonnelId(),
                    p.getFullName(),
                    p.getEmployeeNumber(),
                    p.getPosition(),
                    p.getOfficeName(),
                    p.getProvince(),
                    p.getMunicipality(),
                    p.getBarangay(),
                    p.getZipCode(),
                    p.getAccountStatus(),
                    p.getRoleName()
                });
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("PersonnelRecordsPanel.loadTable", ex);
        }
    }

    private void applyFilter() {
        String text = txtSearch.getText().trim();
        if (text.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(
                javax.swing.RowFilter.regexFilter("(?i)" + text, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10));
        }
    }
}

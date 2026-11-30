package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.dao.ViolatorDAO;
import tvmis_villegas.model.Violator;

public class ViolatorsPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final Color NAVY = new Color(14, 42, 71);
    private static final Color ROYAL = new Color(37, 99, 235);
    private static final Color WHITE = Color.WHITE;
    private static final Color OFFICIAL_PAPER = Color.WHITE;
    private static final Color GRAY_BG = new Color(240, 243, 248);
    private static final Color GRAY_LINE = new Color(222, 226, 232);
    private static final Color TEXT_DARK = new Color(31, 41, 55);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Font FONT_BASE = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 14);

    private PlaceholderTextField txtName, txtLicense, txtAddress, txtContact;
    private PlaceholderTextField txtSearch;
    private JTable table;
    private DefaultTableModel model;
    private ViolatorDAO dao = new ViolatorDAO();
    private int editingId = -1;

    public ViolatorsPanel() {
        setBackground(GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        // Title
        JLabel title = new JLabel("Violators Management");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        // Form card
        JPanel form = card();
        form.setLayout(new GridLayout(2, 5, 8, 8));

        txtName = field("Full Name");
        txtLicense = field("License Number");
        txtAddress = field("Address");
        txtContact = field("Contact Number");

        JButton btnSave = primaryButton("Save Violator");
        JButton btnClear = ghostButton("Clear");
        JButton btnDel = dangerButton("Deactivate");

        form.add(txtName);
        form.add(txtLicense);
        form.add(txtAddress);
        form.add(txtContact);
        form.add(btnSave);
        form.add(btnClear);
        form.add(btnDel);
        form.add(new JLabel());
        form.add(new JLabel());
        form.add(new JLabel());

        add(form, BorderLayout.NORTH);

        // Search
        JPanel search = new JPanel(new BorderLayout(8, 0));
        search.setBackground(GRAY_BG);
        search.setBorder(new EmptyBorder(10, 0, 0, 0));
        txtSearch = new PlaceholderTextField("Search by name or license number...");
        JButton btnSearch = primaryButton("Search");
        JButton btnShowAll = ghostButton("Show All");
        search.add(new JLabel("Search:"), BorderLayout.WEST);
        search.add(txtSearch, BorderLayout.CENTER);
        JPanel right = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));
        right.setBackground(GRAY_BG);
        right.add(btnSearch);
        right.add(btnShowAll);
        search.add(right, BorderLayout.EAST);
        add(search, BorderLayout.CENTER);

        // Table
        String[] cols = {"ID", "Full Name", "License No.", "Address", "Contact", "Status"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        styleTable(table);
        add(new JScrollPane(table), BorderLayout.SOUTH);

        loadTable();

        btnSave.addActionListener(e -> save());
        btnClear.addActionListener(e -> clear());
        btnDel.addActionListener(e -> deactivate());
        btnSearch.addActionListener(e -> search());
        btnShowAll.addActionListener(e -> { txtSearch.setText(""); loadTable(); });
    }

    private JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(OFFICIAL_PAPER);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GRAY_LINE, 1), new EmptyBorder(14, 14, 14, 14)));
        return p;
    }

    private PlaceholderTextField field(String placeholder) {
        PlaceholderTextField f = new PlaceholderTextField(placeholder);
        f.setFont(FONT_BASE);
        return f;
    }

    private JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(ROYAL);
        b.setForeground(WHITE);
        b.setFont(FONT_BOLD);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setMargin(new java.awt.Insets(6, 16, 6, 16));
        return b;
    }

    private JButton ghostButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(WHITE);
        b.setForeground(TEXT_DARK);
        b.setFont(FONT_BASE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createLineBorder(GRAY_LINE, 1));
        b.setMargin(new java.awt.Insets(6, 16, 6, 16));
        return b;
    }

    private JButton dangerButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(new Color(239, 68, 68));
        b.setForeground(WHITE);
        b.setFont(FONT_BASE);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setMargin(new java.awt.Insets(6, 16, 6, 16));
        return b;
    }

    private void styleTable(JTable table) {
        table.setFont(FONT_BASE);
        table.setRowHeight(30);
        table.getTableHeader().setBackground(NAVY);
        table.getTableHeader().setForeground(WHITE);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
    }

    private void loadTable() {
        model.setRowCount(0);
        List<Violator> list = dao.listAll();
        for (Violator v : list) {
            model.addRow(new Object[] {
                v.getViolatorId(), v.getFullName(), v.getLicenseNumber(),
                v.getAddress(), v.getContactNumber(), v.isActive() ? "Active" : "Inactive"
            });
        }
    }

    private void search() {
        String kw = txtSearch.getText().trim();
        if (kw.isEmpty()) { loadTable(); return; }
        model.setRowCount(0);
        List<Violator> list = dao.search(kw);
        for (Violator v : list) {
            model.addRow(new Object[] {
                v.getViolatorId(), v.getFullName(), v.getLicenseNumber(),
                v.getAddress(), v.getContactNumber(), v.isActive() ? "Active" : "Inactive"
            });
        }
    }

    private void save() {
        String name = txtName.getText().trim();
        String license = txtLicense.getText().trim();
        String address = txtAddress.getText().trim();
        String contact = txtContact.getText().trim();

        if (name.isEmpty() || license.isEmpty()) {
            showMsg("Full Name and License Number are required.", false);
            return;
        }

        if (editingId >= 0) {
            if (dao.licenseExists(license, editingId)) {
                showMsg("License number already exists.", false);
                return;
            }
            Violator v = new Violator();
            v.setViolatorId(editingId);
            v.setFullName(name);
            v.setLicenseNumber(license);
            v.setAddress(address);
            v.setContactNumber(contact);
            v.setActive(true);
            if (dao.update(v)) {
                showMsg("Violator updated.", true);
                editingId = -1;
                clear();
                loadTable();
            } else {
                showMsg("Update failed.", false);
            }
        } else {
            if (dao.licenseExists(license, 0)) {
                showMsg("License number already exists.", false);
                return;
            }
            Violator v = new Violator();
            v.setFullName(name);
            v.setLicenseNumber(license);
            v.setAddress(address);
            v.setContactNumber(contact);
            v.setActive(true);
            if (dao.create(v)) {
                showMsg("Violator added.", true);
                clear();
                loadTable();
            } else {
                showMsg("Add failed.", false);
            }
        }
    }

    private void clear() {
        txtName.setText(""); txtLicense.setText(""); txtAddress.setText(""); txtContact.setText("");
        editingId = -1;
    }

    private void deactivate() {
        int row = table.getSelectedRow();
        if (row < 0) { showMsg("Select a violator to deactivate.", false); return; }
        int id = (Integer) model.getValueAt(row, 0);
        if (JOptionPane.showConfirmDialog(this, "Deactivate this violator?") == JOptionPane.YES_OPTION) {
            if (dao.deactivate(id)) { showMsg("Violator deactivated.", true); loadTable(); }
        }
    }

    private void showMsg(String msg, boolean success) {
        JOptionPane.showMessageDialog(this, msg, success ? "Success" : "Error",
            success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }
}

// Placeholder JTextField with placeholder support
class PlaceholderTextField extends JTextField {
    private String placeholder;
    public PlaceholderTextField(String placeholder) {
        this.placeholder = placeholder;
        setText(placeholder);
        setForeground(new Color(100, 116, 139));
        addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent e) {
                if (getText().equals(placeholder)) { setText(""); setForeground(new Color(31, 41, 55)); }
            }
            public void focusLost(java.awt.event.FocusEvent e) {
                if (getText().isEmpty()) { setText(placeholder); setForeground(new Color(100, 116, 139)); }
            }
        });
    }
}

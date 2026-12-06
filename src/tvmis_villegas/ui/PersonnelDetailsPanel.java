package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.text.SimpleDateFormat;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import tvmis_villegas.model.PersonnelRegistration;

/**
 * Read-only details panel for a selected personnel registration requester.
 * Displays information in a clean two-column card layout (Sections A-D).
 * All fields are read-only — administrators cannot modify registration data here.
 */
public class PersonnelDetailsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final Color NAVY = new Color(11, 31, 51);
    private static final Color LIGHT_BG = new Color(243, 246, 250);
    private static final Color BORDER = new Color(226, 232, 240);

    // Section A - Personal Information
    private JLabel lblRequestId;
    private JLabel lblEmployeeId;
    private JLabel lblFullName;
    private JLabel lblContactNumber;
    private JLabel lblOfficialEmail;

    // Section B - Employment Information
    private JLabel lblPosition;
    private JLabel lblLtoOffice;
    private JLabel lblOfficeAddress;

    // Section C - Account Information
    private JLabel lblUsername;
    private JLabel lblAccountStatus;
    private JLabel lblRegistrationDate;
    private JLabel lblApprovalDate;
    private JLabel lblApprovedBy;

    // Section D - Additional Information
    private JLabel lblRegistrationType;
    private JTextArea lblRejectionReason;

    private final SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    public PersonnelDetailsPanel() {
        setBackground(LIGHT_BG);
        setLayout(new BorderLayout(0, 0));
        setBorder(new EmptyBorder(0, 0, 0, 0));

        // Header
        JPanel header = new JPanel(new BorderLayout(0, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));
        JLabel title = new JLabel("Selected Requester Details");
        title.setFont(UiKit.lato(Font.BOLD, 14f));
        title.setForeground(NAVY);
        JLabel subtitle = new JLabel("Read-only registration information for the selected requester.");
        subtitle.setFont(UiKit.lato(Font.PLAIN, 11f));
        subtitle.setForeground(UiKit.SLATE_500);
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);

        // Empty state label
        JLabel emptyLabel = new JLabel("Select a requester from the table to view registration details.");
        emptyLabel.setFont(UiKit.lato(Font.PLAIN, 12f));
        emptyLabel.setForeground(UiKit.SLATE_500);
        emptyLabel.setHorizontalAlignment(JLabel.CENTER);
        emptyLabel.setBorder(new EmptyBorder(40, 0, 0, 0));

        // Content card (shown when a row is selected)
        JPanel content = new JPanel(new BorderLayout(0, 0));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(8, 0, 0, 0));

        JPanel sections = new JPanel(new GridLayout(2, 2, 12, 12));
        sections.setOpaque(false);
        sections.setBorder(new EmptyBorder(0, 0, 0, 0));

        sections.add(buildSectionA());
        sections.add(buildSectionB());
        sections.add(buildSectionC());
        sections.add(buildSectionD());

        content.add(sections, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(emptyLabel, BorderLayout.CENTER);
        add(content, BorderLayout.SOUTH);

        // Initially show empty state
        content.setVisible(false);
    }

    /* ================= Section builders ================= */

    private JPanel buildSectionA() {
        JPanel panel = new JPanel(new BorderLayout(0, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
            new javax.swing.border.MatteBorder(1, 1, 1, 1, BORDER),
            new EmptyBorder(16, 18, 16, 18)));

        JLabel header = new JLabel("A. Personal Information");
        header.setFont(UiKit.lato(Font.BOLD, 11f));
        header.setForeground(NAVY);
        header.setBorder(new EmptyBorder(0, 0, 12, 0));
        panel.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel(new GridLayout(5, 2, 12, 8));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 0, 0, 0));

        lblRequestId = valueLabel("—");
        lblEmployeeId = valueLabel("—");
        lblFullName = valueLabel("—");
        lblContactNumber = valueLabel("—");
        lblOfficialEmail = valueLabel("—");

        body.add(fieldRow("Request ID", lblRequestId));
        body.add(fieldRow("Employee ID", lblEmployeeId));
        body.add(fieldRow("Full Name", lblFullName));
        body.add(fieldRow("Contact Number", lblContactNumber));
        body.add(fieldRow("Official Email", lblOfficialEmail));

        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildSectionB() {
        JPanel panel = new JPanel(new BorderLayout(0, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
            new javax.swing.border.MatteBorder(1, 1, 1, 1, BORDER),
            new EmptyBorder(16, 18, 16, 18)));

        JLabel header = new JLabel("B. Employment Information");
        header.setFont(UiKit.lato(Font.BOLD, 11f));
        header.setForeground(NAVY);
        header.setBorder(new EmptyBorder(0, 0, 12, 0));
        panel.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel(new GridLayout(4, 2, 12, 8));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 0, 0, 0));

        lblPosition = valueLabel("—");
        lblLtoOffice = valueLabel("—");
        lblOfficeAddress = valueLabel("—");
        JLabel lblEmployeeNumber = valueLabel("—");

        body.add(fieldRow("Position", lblPosition));
        body.add(fieldRow("LTO Office", lblLtoOffice));
        body.add(fieldRow("Office Address", lblOfficeAddress));
        body.add(fieldRow("Employee Number", lblEmployeeNumber));

        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildSectionC() {
        JPanel panel = new JPanel(new BorderLayout(0, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
            new javax.swing.border.MatteBorder(1, 1, 1, 1, BORDER),
            new EmptyBorder(16, 18, 16, 18)));

        JLabel header = new JLabel("C. Account Information");
        header.setFont(UiKit.lato(Font.BOLD, 11f));
        header.setForeground(NAVY);
        header.setBorder(new EmptyBorder(0, 0, 12, 0));
        panel.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel(new GridLayout(6, 2, 12, 8));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 0, 0, 0));

        lblUsername = valueLabel("—");
        lblAccountStatus = valueLabel("—");
        lblRegistrationDate = valueLabel("—");
        lblApprovalDate = valueLabel("—");
        lblApprovedBy = valueLabel("—");

        body.add(fieldRow("Username", lblUsername));
        body.add(fieldRow("Account Status", lblAccountStatus));
        body.add(fieldRow("Registration Date", lblRegistrationDate));
        body.add(fieldRow("Approval Date", lblApprovalDate));
        body.add(fieldRow("Approved By", lblApprovedBy));
        body.add(new JLabel()); // spacer for 6-row grid

        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildSectionD() {
        JPanel panel = new JPanel(new BorderLayout(0, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
            new javax.swing.border.MatteBorder(1, 1, 1, 1, BORDER),
            new EmptyBorder(16, 18, 16, 18)));

        JLabel header = new JLabel("D. Additional Information");
        header.setFont(UiKit.lato(Font.BOLD, 11f));
        header.setForeground(NAVY);
        header.setBorder(new EmptyBorder(0, 0, 12, 0));
        panel.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel(new GridLayout(3, 2, 12, 8));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 0, 0, 0));

        lblRegistrationType = valueLabel("New Registration");
        lblRejectionReason = new JTextArea(3, 20);
        lblRejectionReason.setEditable(false);
        lblRejectionReason.setLineWrap(true);
        lblRejectionReason.setWrapStyleWord(true);
        lblRejectionReason.setBackground(UiKit.SLATE_50);
        lblRejectionReason.setBorder(BorderFactory.createCompoundBorder(
            new javax.swing.border.LineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(6, 10, 6, 10)));
        lblRejectionReason.setFont(UiKit.F_FIELD);

        body.add(fieldRow("Registration Type", lblRegistrationType));
        body.add(fieldRow("Rejection Reason", lblRejectionReason));
        body.add(new JLabel()); // spacer

        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    /* ================= Field helpers ================= */

    private JPanel fieldRow(String label, Component value) {
        JPanel row = new JPanel(new BorderLayout(4, 4));
        row.setOpaque(false);
        JLabel lab = new JLabel(label);
        lab.setFont(UiKit.lato(Font.BOLD, 10f));
        lab.setForeground(UiKit.SLATE_500);
        row.add(lab, BorderLayout.NORTH);
        row.add(value, BorderLayout.CENTER);
        return row;
    }

    private JLabel valueLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UiKit.F_MONO);
        l.setForeground(UiKit.SLATE_700);
        return l;
    }

    /* ================= Public API ================= */

    /**
     * Populates all fields from a registration record.
     * Status badge color is applied to the Account Status field.
     */
    public void showDetails(PersonnelRegistration reg) {
        lblRequestId.setText(String.valueOf(reg.getRequestId()));
        lblEmployeeId.setText(String.valueOf(reg.getEmployeeId()));
        lblFullName.setText(reg.getFullName() != null ? reg.getFullName() : "—");
        lblContactNumber.setText(reg.getContactNumber() != null && !reg.getContactNumber().isEmpty()
            ? reg.getContactNumber() : "—");
        lblOfficialEmail.setText(reg.getOfficialEmail() != null ? reg.getOfficialEmail() : "—");
        lblPosition.setText(reg.getPosition() != null ? reg.getPosition() : "—");
        lblLtoOffice.setText(reg.getLtoOffice() != null ? reg.getLtoOffice() : "—");
        lblOfficeAddress.setText(reg.getOfficeAddress() != null ? reg.getOfficeAddress() : "—");
        lblUsername.setText(reg.getUsername() != null ? reg.getUsername() : "—");

        String status = reg.getAccountStatus() != null ? reg.getAccountStatus() : "—";
        lblAccountStatus.setText(status);
        applyStatusColor(lblAccountStatus, status);

        lblRegistrationDate.setText(reg.getRegistrationDate() != null
            ? sdf.format(reg.getRegistrationDate()) : "—");
        lblApprovalDate.setText(reg.getApprovalDate() != null
            ? sdf.format(reg.getApprovalDate()) : "—");
        lblApprovedBy.setText(reg.getApprovedBy() != null ? reg.getApprovedBy() : "—");

        lblRegistrationType.setText("New Personnel Registration");
        String reason = reg.getRejectionReason();
        if (reason != null && !reason.isEmpty()) {
            lblRejectionReason.setText(reason);
        } else {
            lblRejectionReason.setText("(no reason recorded)");
        }
    }

    /** Clears all fields and shows the empty state. */
    public void clear() {
        lblRequestId.setText("—");
        lblEmployeeId.setText("—");
        lblFullName.setText("—");
        lblContactNumber.setText("—");
        lblOfficialEmail.setText("—");
        lblPosition.setText("—");
        lblLtoOffice.setText("—");
        lblOfficeAddress.setText("—");
        lblUsername.setText("—");
        lblAccountStatus.setText("—");
        lblAccountStatus.setOpaque(false);
        lblRegistrationDate.setText("—");
        lblApprovalDate.setText("—");
        lblApprovedBy.setText("—");
        lblRegistrationType.setText("—");
        lblRejectionReason.setText("—");
    }

    private void applyStatusColor(JLabel label, String status) {
        if (status == null) return;
        Color bg, fg;
        switch (status.toUpperCase()) {
            case "PENDING":  bg = new Color(254, 243, 199); fg = new Color(180, 83, 9); break;
            case "APPROVED": bg = new Color(209, 250, 229); fg = new Color(4, 120, 87); break;
            case "REJECTED": bg = new Color(254, 226, 226); fg = new Color(185, 28, 28); break;
            case "SUSPENDED": bg = UiKit.SLATE_50; fg = UiKit.SLATE_500; break;
            default: bg = UiKit.SLATE_50; fg = UiKit.SLATE_500; break;
        }
        label.setBackground(bg);
        label.setForeground(fg);
        label.setOpaque(true);
        label.setBorder(new EmptyBorder(2, 8, 2, 8));
    }
}

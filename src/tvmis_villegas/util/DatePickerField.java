package tvmis_villegas.util;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.Document;

import tvmis_villegas.ui.PlaceholderTextField;
import tvmis_villegas.ui.UiKit;

/**
 * Reusable {@link LocalDate} field with a popup spinner-based date picker.
 *
 * <p>TVMIS previously asked users to type dates in {@code YYYY-MM-DD} format
 * into plain text fields, which led to parsing errors. This component accepts
 * typed input and offers a chooser dialog (year / month / day spinners) so
 * users never type an invalid calendar date.</p>
 *
 * <pre>
 * DatePickerField picker = new DatePickerField("Violation date (YYYY-MM-DD)");
 * picker.addDateListener(date -> { // use date });
 * </pre>
 */
public class DatePickerField extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final PlaceholderTextField text;
    private final JButton choose;
    private final JLabel status;
    private final java.util.List<java.util.function.Consumer<LocalDate>> listeners =
            new java.util.ArrayList<>();

    private LocalDate value;

    public DatePickerField(String placeholder) {
        super(new BorderLayout(6, 0));
        setBorder(BorderFactory.createCompoundBorder(
                new javax.swing.border.LineBorder(UiKit.SLATE_200, 1),
                new EmptyBorder(6, 10, 6, 10)));

        text = new PlaceholderTextField(placeholder);
        text.setFont(UiKit.F_FIELD);
        text.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { parseText(); }
            public void removeUpdate(DocumentEvent e) { parseText(); }
            public void changedUpdate(DocumentEvent e) { parseText(); }
        });
        text.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ENTER) {
                    parseText();
                }
            }
        });

        choose = new JButton("…");
        choose.setFont(UiKit.F_FIELD.deriveFont(java.awt.Font.BOLD, 14f));
        choose.setPreferredSize(new Dimension(30, 0));
        choose.setMinimumSize(new Dimension(30, 0));
        choose.setMaximumSize(new Dimension(30, 0));
        choose.setToolTipText("Choose a date");
        choose.addActionListener(e -> openPicker());

        status = new JLabel();
        status.setFont(UiKit.F_FIELD.deriveFont(java.awt.Font.PLAIN, 10f));
        status.setForeground(UiKit.SLATE_500);

        add(text, BorderLayout.CENTER);
        add(choose, BorderLayout.EAST);
        add(status, BorderLayout.SOUTH);

        UiKit.setFieldHeight(text);
    }

    /** Set the selected date (programmatically). */
    public void setValue(LocalDate date) {
        this.value = date;
        text.setText(date == null ? "" : date.format(FMT));
        status.setText("");
    }

    /** Get the selected date, or {@code null} if none/invalid. */
    public LocalDate getValue() {
        return value;
    }

    /** Register a callback fired whenever the value changes. */
    public void addDateListener(java.util.function.Consumer<LocalDate> listener) {
        listeners.add(listener);
    }

    private void parseText() {
        String raw = text.getText().trim();
        if (raw.isEmpty()) {
            value = null;
            status.setText("");
            return;
        }
        try {
            LocalDate d = LocalDate.parse(raw, FMT);
            value = d;
            status.setText("");
            fire(d);
        } catch (DateTimeParseException ex) {
            // keep last valid value; flag the field until corrected
            status.setText("Invalid date (YYYY-MM-DD)");
            status.setForeground(UiKit.RED_800);
        }
    }

    private void fire(LocalDate d) {
        for (java.util.function.Consumer<LocalDate> l : listeners) {
            l.accept(d);
        }
    }

    private void openPicker() {
        LocalDate start = value != null ? value : LocalDate.now();

        JDialog d = new JDialog(WindowUtils.ownerWindow(this), "Choose date",
                Dialog.ModalityType.APPLICATION_MODAL);
        d.setSize(340, 300);
        d.setLocationRelativeTo(WindowUtils.ownerWindow(this));
        d.setLayout(new BorderLayout(10, 10));
        d.getRootPane().setBorder(new EmptyBorder(12, 12, 12, 12));

        int year = start.getYear();
        int month = start.getMonthValue();
        int day = start.getDayOfMonth();

        JSpinner spinYear = new JSpinner(new SpinnerNumberModel(year, 1900, 2100, 1));
        JSpinner spinMonth = new JSpinner(new SpinnerNumberModel(month, 1, 12, 1));
        JSpinner spinDay = new JSpinner(new SpinnerNumberModel(day, 1, 31, 1));

        spinYear.setEditor(new javax.swing.JSpinner.NumberEditor(spinYear, "####"));
        spinMonth.setEditor(new javax.swing.JSpinner.NumberEditor(spinMonth, "00"));
        spinDay.setEditor(new javax.swing.JSpinner.NumberEditor(spinDay, "00"));

        spinYear.setPreferredSize(new Dimension(70, 30));
        spinMonth.setPreferredSize(new Dimension(60, 30));
        spinDay.setPreferredSize(new Dimension(60, 30));

        java.lang.Runnable clampDay = () -> {
            int y = (Integer) spinYear.getValue();
            int m = (Integer) spinMonth.getValue();
            int max = java.time.YearMonth.of(y, m).lengthOfMonth();
            int cur = (Integer) spinDay.getValue();
            if (cur > max) {
                spinDay.setValue(max);
            }
            ((SpinnerNumberModel) spinDay.getModel()).setMaximum(max);
        };
        spinYear.addChangeListener(ev -> clampDay.run());
        spinMonth.addChangeListener(ev -> clampDay.run());
        clampDay.run();

        JPanel spinners = new JPanel(new GridLayout(3, 2, 8, 6));
        spinners.setBorder(new EmptyBorder(0, 0, 8, 0));
        spinners.add(new JLabel("Year:"));
        spinners.add(spinYear);
        spinners.add(new JLabel("Month:"));
        spinners.add(spinMonth);
        spinners.add(new JLabel("Day:"));
        spinners.add(spinDay);

        // Today button
        JButton btnToday = new JButton("Today");
        btnToday.addActionListener(ev -> {
            LocalDate today = LocalDate.now();
            spinYear.setValue(today.getYear());
            spinMonth.setValue(today.getMonthValue());
            spinDay.setValue(today.getDayOfMonth());
        });

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.add(spinners, BorderLayout.CENTER);
        topRow.add(btnToday, BorderLayout.EAST);

        JButton ok = new JButton("OK");
        JButton cancel = new JButton("Cancel");
        ok.addActionListener(ev -> {
            int y = (Integer) spinYear.getValue();
            int m = (Integer) spinMonth.getValue();
            int dd = (Integer) spinDay.getValue();
            try {
                LocalDate picked = LocalDate.of(y, m, dd);
                setValue(picked);
                fire(picked);
            } catch (Exception ex) {
                UiNotify.error(d, "Invalid calendar date.", "Choose date");
                return;
            }
            d.dispose();
        });
        cancel.addActionListener(ev -> d.dispose());
        d.getRootPane().setDefaultButton(ok);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bottom.setOpaque(false);
        bottom.add(cancel);
        bottom.add(ok);

        d.add(topRow, BorderLayout.NORTH);
        d.add(bottom, BorderLayout.SOUTH);
        d.setVisible(true);
    }
}

/**
 * Small helper to find the owning {@link Window} for a component.
 */
final class WindowUtils {
    private WindowUtils() {
    }

    static Window ownerWindow(Component c) {
        Component root = c;
        while (root != null && !(root instanceof Window)) {
            root = root.getParent();
        }
        return (Window) root;
    }
}

package tvmis_villegas.util;

import java.awt.Component;
import javax.swing.JOptionPane;

/**
 * Standardized user notifications for TVMIS panels.
 *
 * <p>Use these instead of inline {@link javax.swing.JOptionPane} calls so every
 * panel shows consistent titles, message types, and parent-component behavior.</p>
 */
public final class UiNotify {

    private UiNotify() {
        // utility class
    }

    /** Information message. */
    public static void info(Component parent, String message) {
        info(parent, message, "Information");
    }

    /** Information message with a custom title. */
    public static void info(Component parent, String message, String title) {
        JOptionPane.showMessageDialog(parent, message, title,
                JOptionPane.INFORMATION_MESSAGE);
    }

    /** Success message. */
    public static void success(Component parent, String message) {
        success(parent, message, "Success");
    }

    /** Success message with a custom title. */
    public static void success(Component parent, String message, String title) {
        JOptionPane.showMessageDialog(parent, message, title,
                JOptionPane.INFORMATION_MESSAGE);
    }

    /** Warning message. */
    public static void warn(Component parent, String message) {
        warn(parent, message, "Validation");
    }

    /** Warning message with a custom title. */
    public static void warn(Component parent, String message, String title) {
        JOptionPane.showMessageDialog(parent, message, title,
                JOptionPane.WARNING_MESSAGE);
    }

    /** Error message. */
    public static void error(Component parent, String message) {
        error(parent, message, "Error");
    }

    /** Error message with a custom title. */
    public static void error(Component parent, String message, String title) {
        JOptionPane.showMessageDialog(parent, message, title,
                JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Yes/No confirmation. Returns {@code true} when the user chose Yes.
     */
    public static boolean confirm(Component parent, String message) {
        return confirm(parent, message, "Confirm");
    }

    /** Yes/No confirmation with a custom title. */
    public static boolean confirm(Component parent, String message, String title) {
        int result = JOptionPane.showConfirmDialog(parent, message, title,
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        return result == JOptionPane.YES_OPTION;
    }

    /**
     * Single-line text input. Returns the entered text, or {@code null} if the
     * user cancelled.
     */
    public static String input(Component parent, String message) {
        return input(parent, message, "Input");
    }

    /** Single-line text input with a custom title. */
    public static String input(Component parent, String message, String title) {
        return JOptionPane.showInputDialog(parent, message, title,
                JOptionPane.QUESTION_MESSAGE);
    }

    /**
     * Shows one or more validation errors as a single warning dialog. Each error
     * is listed on its own line.
     */
    public static void validationErrors(Component parent, java.util.List<String> errors) {
        if (errors == null || errors.isEmpty()) {
            return;
        }
        StringBuilder b = new StringBuilder();
        b.append("Please correct the following:").append(System.lineSeparator());
        for (String e : errors) {
            b.append("• ").append(e).append(System.lineSeparator());
        }
        warn(parent, b.toString(), "Validation errors");
    }
}

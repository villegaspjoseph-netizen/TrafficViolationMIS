package tvmis_villegas.util;

import java.awt.Component;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Shared form validation for TVMIS panels.
 *
 * <p>Collects all validation problems into a list instead of interrupting the
 * user with one dialog per field. Call {@link #validationErrors} or render the
 * list inline (e.g., in an error banner) after validation.</p>
 *
 * <pre>
 * List&lt;String&gt; errors = new ArrayList&lt;&gt;();
 * errors.addAll(required(txtFineAmount.getText(), "Fine amount"));
 * errors.addAll(positiveMoney(txtFineAmount.getText(), "Fine amount"));
 * errors.addAll(notFuture(datePicker.getValue(), "Violation date"));
 * if (!errors.isEmpty()) { UiNotify.validationErrors(this, errors); return; }
 * </pre>
 */
public final class ValidationUtils {

    private static final Pattern CODE_PATTERN =
            Pattern.compile("^[A-Z0-9][A-Z0-9-]{2,}$");

    private ValidationUtils() {
        // utility class
    }

    /** A required text field must be present and non-blank. */
    public static List<String> required(String value, String fieldName) {
        List<String> errors = new ArrayList<>();
        if (value == null || value.trim().isEmpty()) {
            errors.add(fieldName + " is required.");
        }
        return errors;
    }

    /** A required selection (combo) must not be null or a placeholder. */
    public static List<String> required(Object value, String fieldName,
                                        String... placeholders) {
        List<String> errors = new ArrayList<>();
        if (value == null) {
            errors.add(fieldName + " is required.");
            return errors;
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            errors.add(fieldName + " is required.");
            return errors;
        }
        for (String p : placeholders) {
            if (text.equalsIgnoreCase(p)) {
                errors.add("Please select a " + fieldName + ".");
                break;
            }
        }
        return errors;
    }

    /** A monetary amount must be present, numeric, and greater than zero. */
    public static List<String> positiveMoney(String text, String fieldName) {
        List<String> errors = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) {
            errors.add(fieldName + " is required.");
            return errors;
        }
        java.math.BigDecimal amount = Money.parse(text);
        if (amount == null) {
            errors.add(fieldName + " must be a valid amount (e.g. 500.00).");
        } else if (amount.signum() <= 0) {
            errors.add(fieldName + " must be greater than zero.");
        }
        return errors;
    }

    /** A monetary amount may be blank, but if present must be non-negative. */
    public static List<String> optionalMoney(String text, String fieldName) {
        List<String> errors = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) {
            return errors;
        }
        java.math.BigDecimal amount = Money.parse(text);
        if (amount == null) {
            errors.add(fieldName + " must be a valid amount.");
        } else if (amount.signum() < 0) {
            errors.add(fieldName + " cannot be negative.");
        }
        return errors;
    }

    /**
     * A date must not be null. Pass {@code allowFuture = false} to reject dates
     * after today (useful for violation and payment dates).
     */
    public static List<String> requiredDate(LocalDate value, String fieldName,
                                            boolean allowFuture) {
        List<String> errors = new ArrayList<>();
        if (value == null) {
            errors.add(fieldName + " is required.");
            return errors;
        }
        if (!allowFuture && value.isAfter(LocalDate.now())) {
            errors.add(fieldName + " cannot be in the future.");
        }
        return errors;
    }

    /**
     * A free-text violation code such as {@code LTO-01}. Uppercase letters,
     * digits, and hyphens only, at least 3 characters.
     */
    public static List<String> violationCode(String code, String fieldName) {
        List<String> errors = new ArrayList<>();
        errors.addAll(required(code, fieldName));
        if (errors.isEmpty() && !CODE_PATTERN.matcher(code.trim()).matches()) {
            errors.add(fieldName + " must be at least 3 characters "
                    + "(uppercase letters, digits, hyphens), e.g. LTO-01.");
        }
        return errors;
    }

    /** A date string in {@code yyyy-MM-dd} form. */
    public static List<String> dateString(String text, String fieldName,
                                          boolean allowFuture) {
        List<String> errors = new ArrayList<>();
        errors.addAll(required(text, fieldName));
        if (!errors.isEmpty()) {
            return errors;
        }
        try {
            LocalDate date = LocalDate.parse(text.trim(),
                    DateTimeFormatter.ISO_LOCAL_DATE);
            errors.addAll(requiredDate(date, fieldName, allowFuture));
        } catch (DateTimeParseException e) {
            errors.add(fieldName + " must be a valid date (YYYY-MM-DD).");
        }
        return errors;
    }

    /** Combines multiple error lists into one. */
    @SafeVarargs
    public static List<String> all(List<String>... lists) {
        List<String> combined = new ArrayList<>();
        for (List<String> list : lists) {
            if (list != null) {
                combined.addAll(list);
            }
        }
        return combined;
    }
}

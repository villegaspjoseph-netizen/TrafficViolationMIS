package tvmis_villegas.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Money formatting and parsing for TVMIS.
 *
 * <p>Government finance values should use {@link BigDecimal}, never {@code
 * double}, to avoid floating-point rounding errors. This class formats amounts
 * with the Philippine peso ({@code ₱}) and parses user-entered text that may
 * include the peso sign, commas, or spaces.</p>
 */
public final class Money {

    private static final NumberFormat CURRENCY =
            NumberFormat.getCurrencyInstance(new Locale("en", "PH"));

    private Money() {
        // utility class
    }

    static {
        CURRENCY.setMinimumFractionDigits(2);
        CURRENCY.setMaximumFractionDigits(2);
        CURRENCY.setRoundingMode(RoundingMode.HALF_UP);
    }

    /** Format a monetary amount as {@code ₱1,234.50}. */
    public static String format(BigDecimal amount) {
        if (amount == null) {
            return "₱0.00";
        }
        return CURRENCY.format(amount);
    }

    /** Format a monetary amount as {@code ₱1,234.50} (double overload). */
    public static String format(double amount) {
        return format(BigDecimal.valueOf(amount));
    }

    /**
     * Parse a user-entered amount into a {@link BigDecimal}. Accepts {@code
     * ₱}, commas, and surrounding whitespace. Returns {@code null} when the
     * text is blank or not a valid number.
     */
    public static BigDecimal parse(String text) {
        if (text == null) {
            return null;
        }
        String cleaned = text.trim()
                .replace("₱", "")
                .replace("PHP", "")
                .replace("Php", "")
                .replace(",", "")
                .trim();
        if (cleaned.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Check whether the text represents a valid, parseable amount. */
    public static boolean isValid(String text) {
        return parse(text) != null;
    }
}

package tvmis_villegas.ui;

import java.awt.Color;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import javax.swing.JTextField;

/**
 * A text field that shows a placeholder hint when empty and unfocused.
 * The hint is purely visual — {@code getText()} returns the real content.
 */
public class PlaceholderTextField extends JTextField {

    private static final long serialVersionUID = 1L;
    private final String placeholder;

    public PlaceholderTextField(String placeholder) {
        this.placeholder = placeholder;
        setText(placeholder);
        setForeground(new Color(100, 116, 139));
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (getText().equals(placeholder)) {
                    setText("");
                    setForeground(new Color(31, 41, 55));
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (getText().isEmpty()) {
                    setText(placeholder);
                    setForeground(new Color(100, 116, 139));
                }
            }
        });
    }

    public String getPlaceholder() {
        return placeholder;
    }
}

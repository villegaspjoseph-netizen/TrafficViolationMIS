package tvmis_villegas;

import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.UIManager;

/**
 * Entry point for TVMIS (TrafficViolationMIS).
 * Launches the login form with FlatLaf look and feel.
 */
public class TVMIS_villegas {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
            // Subtle UI refinements for a cleaner desktop look
            UIManager.put("Button.arc", 8);
            UIManager.put("Component.arc", 8);
            UIManager.put("TextComponent.arc", 8);
            UIManager.put("ScrollBar.arc", 10);
            UIManager.put("CheckBox.arc", 8);
            UIManager.put("RadioButton.arc", 8);
        } catch (Exception ex) {
            System.err.println("FlatLaf initialization failed: " + ex.getMessage());
        }
        java.awt.EventQueue.invokeLater(() -> new login().setVisible(true));
    }
}

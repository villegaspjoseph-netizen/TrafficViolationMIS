package tvmis_villegas.fx;

import javafx.animation.FadeTransition;
import javafx.application.Application;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.util.Duration;
import tvmis_villegas.fx.ui.FxComponents;
import tvmis_villegas.fx.ui.ToastManager;
import tvmis_villegas.fx.views.LoginView;
import tvmis_villegas.fx.views.MainShellView;
import tvmis_villegas.fx.views.SignUpView;
import tvmis_villegas.images.Images;
import tvmis_villegas.model.Session;

/**
 * Primary JavaFX Application host for TVMIS Region XI.
 * Manages top-level screen transitions (Login, Registration, Main Shell),
 * bundled typography, global stylesheet, toast overlay, and session activity touch.
 */
public class TvmisFxApp extends Application {

    private Stage primaryStage;
    private StackPane rootStack;
    private StackPane viewHost;
    private ToastManager toast;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        loadFonts();

        viewHost = new StackPane();
        toast = new ToastManager();

        rootStack = new StackPane(viewHost, toast.getOverlayNode());

        Scene scene = new Scene(rootStack, 1320, 820);
        FxComponents.applyStylesheet(scene);

        // Keep 30-minute inactivity timeout accurate on user interaction
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> Session.getInstance().touch());
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> Session.getInstance().touch());

        Image appIcon = FxComponents.loadFxImage(Images.BADGE);
        if (appIcon != null) {
            stage.getIcons().add(appIcon);
        }

        stage.setTitle("TVMIS — LTO Region XI");
        stage.setMinWidth(1040);
        stage.setMinHeight(700);
        stage.setScene(scene);

        showLogin();
        stage.show();
    }

    private void loadFonts() {
        try (var reg = getClass().getResourceAsStream("/tvmis_villegas/ui/fonts/Lato-Regular.ttf");
             var bold = getClass().getResourceAsStream("/tvmis_villegas/ui/fonts/Lato-Bold.ttf")) {
            if (reg != null) {
                Font.loadFont(reg, 13);
            }
            if (bold != null) {
                Font.loadFont(bold, 13);
            }
        } catch (Exception ignored) {
        }
    }

    public void showLogin() {
        primaryStage.setTitle("TVMIS — LTO Region XI Sign In");
        setView(new LoginView(this));
    }

    public void showSignUp() {
        primaryStage.setTitle("TVMIS — LTO Region XI Personnel Registration");
        setView(new SignUpView(this));
    }

    public void showMainShell() {
        primaryStage.setTitle("TVMIS — Traffic Violation Management Information System (LTO Region XI)");
        if (primaryStage.getWidth() < 1200) {
            primaryStage.setWidth(1360);
            primaryStage.setHeight(850);
            primaryStage.centerOnScreen();
        }
        setView(new MainShellView(this));
    }

    private void setView(Node node) {
        node.setOpacity(0);
        viewHost.getChildren().setAll(node);
        FadeTransition ft = new FadeTransition(Duration.millis(160), node);
        ft.setFromValue(0);
        ft.setToValue(1);
        ft.play();
    }

    public ToastManager getToast() {
        return toast;
    }

    public Stage getPrimaryStage() {
        return primaryStage;
    }
}

package tvmis_villegas.fx.ui;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Non-blocking bottom-right animated toast notification manager.
 */
public final class ToastManager {

    public enum Level {
        SUCCESS("#10B981", FxIcons.Kind.CHECK),
        INFO("#3B82F6", FxIcons.Kind.INFO),
        WARNING("#F59E0B", FxIcons.Kind.ALERT),
        ERROR("#EF4444", FxIcons.Kind.CLOSE);

        final String colorHex;
        final FxIcons.Kind iconKind;

        Level(String colorHex, FxIcons.Kind iconKind) {
            this.colorHex = colorHex;
            this.iconKind = iconKind;
        }
    }

    private final VBox stack;

    public ToastManager() {
        stack = new VBox(10);
        stack.setAlignment(Pos.BOTTOM_RIGHT);
        stack.setPadding(new Insets(0, 22, 22, 0));
        stack.setPickOnBounds(false);
        stack.setMaxSize(420, VBox.USE_PREF_SIZE);
        StackPane.setAlignment(stack, Pos.BOTTOM_RIGHT);
    }

    public Node getOverlayNode() {
        return stack;
    }

    public void success(String title, String message) {
        show(Level.SUCCESS, title, message);
    }

    public void info(String title, String message) {
        show(Level.INFO, title, message);
    }

    public void warn(String title, String message) {
        show(Level.WARNING, title, message);
    }

    public void error(String title, String message) {
        show(Level.ERROR, title, message);
    }

    public void show(Level level, String title, String message) {
        Platform.runLater(() -> {
            HBox card = new HBox(12);
            card.getStyleClass().add("toast-card");
            card.setAlignment(Pos.CENTER_LEFT);
            card.setMaxWidth(390);
            card.setMinWidth(290);

            StackPane iconCircle = new StackPane(FxIcons.icon(level.iconKind, 15, "#FFFFFF"));
            iconCircle.setMinSize(28, 28);
            iconCircle.setPrefSize(28, 28);
            iconCircle.setMaxSize(28, 28);
            iconCircle.setStyle("-fx-background-color: " + level.colorHex + "; -fx-background-radius: 999px;");

            VBox textCol = new VBox(2);
            HBox.setHgrow(textCol, Priority.ALWAYS);
            Label lblTitle = new Label(title);
            lblTitle.setStyle("-fx-text-fill: #F8FAFC; -fx-font-weight: bold; -fx-font-size: 13px;");
            lblTitle.setWrapText(true);
            textCol.getChildren().add(lblTitle);

            if (message != null && !message.isBlank()) {
                Label lblMsg = new Label(message);
                lblMsg.setStyle("-fx-text-fill: #CBD5E1; -fx-font-size: 12px;");
                lblMsg.setWrapText(true);
                textCol.getChildren().add(lblMsg);
            }

            Button closeBtn = new Button();
            closeBtn.setGraphic(FxIcons.icon(FxIcons.Kind.CLOSE, 14, "#94A3B8"));
            closeBtn.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-padding: 4;");
            closeBtn.setOnAction(e -> dismiss(card));

            card.getChildren().addAll(iconCircle, textCol, closeBtn);

            if (stack.getChildren().size() >= 4) {
                stack.getChildren().remove(0);
            }
            card.setOpacity(0);
            card.setTranslateY(12);
            stack.getChildren().add(card);

            FadeTransition fadeIn = new FadeTransition(Duration.millis(180), card);
            fadeIn.setFromValue(0);
            fadeIn.setToValue(1);

            TranslateTransition slideIn = new TranslateTransition(Duration.millis(180), card);
            slideIn.setFromY(12);
            slideIn.setToY(0);

            new ParallelTransition(fadeIn, slideIn).play();

            PauseTransition delay = new PauseTransition(Duration.seconds(level == Level.ERROR ? 5.0 : 3.5));
            delay.setOnFinished(e -> dismiss(card));
            delay.play();
        });
    }

    private void dismiss(HBox card) {
        if (!stack.getChildren().contains(card)) {
            return;
        }
        FadeTransition fadeOut = new FadeTransition(Duration.millis(160), card);
        fadeOut.setFromValue(card.getOpacity());
        fadeOut.setToValue(0);
        fadeOut.setOnFinished(e -> stack.getChildren().remove(card));
        fadeOut.play();
    }
}

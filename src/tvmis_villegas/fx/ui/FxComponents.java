package tvmis_villegas.fx.ui;

import java.awt.image.BufferedImage;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Optional;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import tvmis_villegas.images.Images;

/**
 * Shared JavaFX UI primitives and styled builders for TVMIS.
 */
public final class FxComponents {

    private static final NumberFormat PESO_FMT = NumberFormat.getNumberInstance(Locale.US);

    static {
        PESO_FMT.setMinimumFractionDigits(2);
        PESO_FMT.setMaximumFractionDigits(2);
    }

    private FxComponents() {
    }

    public static String formatPeso(double amount) {
        return "\u20B1 " + PESO_FMT.format(amount);
    }

    public static VBox card(double padding) {
        VBox box = new VBox(12);
        box.getStyleClass().add("card");
        box.setPadding(new Insets(padding));
        return box;
    }

    public static VBox insetCard(double padding) {
        VBox box = new VBox(8);
        box.getStyleClass().add("card-inset");
        box.setPadding(new Insets(padding));
        return box;
    }

    public static VBox sectionHeader(String titleText, String subtitleText) {
        VBox box = new VBox(3);
        Label title = new Label(titleText);
        title.getStyleClass().add("section-title");
        box.getChildren().add(title);
        if (subtitleText != null && !subtitleText.isBlank()) {
            Label sub = new Label(subtitleText);
            sub.getStyleClass().add("section-subtitle");
            sub.setWrapText(true);
            box.getChildren().add(sub);
        }
        return box;
    }

    public static final class KpiCard extends VBox {
        private final Label lblValue;
        private final Label lblHint;

        public KpiCard(String title, String value, String hint,
                       FxIcons.Kind iconKind, String accentHex, String tintHex,
                       Runnable onClick) {
            super(8);
            getStyleClass().add("kpi-card");

            HBox top = new HBox(10);
            top.setAlignment(Pos.CENTER_LEFT);

            Label lblTitle = new Label(title);
            lblTitle.getStyleClass().add("kpi-label");
            lblTitle.setWrapText(true);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            StackPane iconBox = new StackPane(FxIcons.icon(iconKind, 18, accentHex));
            iconBox.getStyleClass().add("kpi-icon-box");
            iconBox.setStyle("-fx-background-color: " + tintHex + ";");

            top.getChildren().addAll(lblTitle, spacer, iconBox);

            lblValue = new Label(value);
            lblValue.getStyleClass().add("kpi-value");

            lblHint = new Label(hint == null ? "" : hint);
            lblHint.getStyleClass().add("kpi-hint");

            getChildren().addAll(top, lblValue, lblHint);

            if (onClick != null) {
                setOnMouseClicked(e -> onClick.run());
            }
        }

        public void setValue(String value) {
            lblValue.setText(value);
        }

        public void setHint(String hint) {
            lblHint.setText(hint);
        }
    }

    public static Button primaryButton(String text, FxIcons.Kind icon) {
        Button b = new Button(text);
        b.getStyleClass().add("btn-primary");
        if (icon != null) {
            b.setGraphic(FxIcons.icon(icon, 15, "#FFFFFF"));
            b.setGraphicTextGap(8);
        }
        return b;
    }

    public static Button secondaryButton(String text, FxIcons.Kind icon) {
        Button b = new Button(text);
        b.getStyleClass().add("btn-secondary");
        if (icon != null) {
            b.setGraphic(FxIcons.icon(icon, 15, "#334155"));
            b.setGraphicTextGap(8);
        }
        return b;
    }

    public static Button successButton(String text, FxIcons.Kind icon) {
        Button b = new Button(text);
        b.getStyleClass().add("btn-success");
        if (icon != null) {
            b.setGraphic(FxIcons.icon(icon, 15, "#FFFFFF"));
            b.setGraphicTextGap(8);
        }
        return b;
    }

    public static Button dangerButton(String text, FxIcons.Kind icon) {
        Button b = new Button(text);
        b.getStyleClass().add("btn-danger");
        if (icon != null) {
            b.setGraphic(FxIcons.icon(icon, 15, "#FFFFFF"));
            b.setGraphicTextGap(8);
        }
        return b;
    }

    public static Button ghostButton(String text, FxIcons.Kind icon) {
        Button b = new Button(text);
        b.getStyleClass().add("btn-ghost");
        if (icon != null) {
            b.setGraphic(FxIcons.icon(icon, 15, "#475569"));
            b.setGraphicTextGap(7);
        }
        return b;
    }

    public static VBox formField(String labelText, Control control, boolean required) {
        VBox wrap = new VBox(5);
        HBox labelRow = new HBox(3);
        labelRow.setAlignment(Pos.CENTER_LEFT);
        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");
        labelRow.getChildren().add(label);
        if (required) {
            Label star = new Label("*");
            star.setStyle("-fx-text-fill: #DC2626; -fx-font-weight: bold; -fx-font-size: 12px;");
            labelRow.getChildren().add(star);
        }
        if (!control.getStyleClass().contains("field-input")
                && !control.getStyleClass().contains("field-readonly")) {
            control.getStyleClass().add("field-input");
        }
        control.setMaxWidth(Double.MAX_VALUE);
        wrap.getChildren().addAll(labelRow, control);
        return wrap;
    }

    public static final class SearchBar extends HBox {
        private final TextField field;
        private final Button clearBtn;

        public SearchBar(String prompt) {
            super(6);
            getStyleClass().add("search-box");
            setAlignment(Pos.CENTER_LEFT);

            Node searchIcon = FxIcons.icon(FxIcons.Kind.SEARCH, 15, "#64748B");

            field = new TextField();
            field.setPromptText(prompt);
            field.getStyleClass().add("search-input-bare");
            HBox.setHgrow(field, Priority.ALWAYS);

            clearBtn = new Button();
            clearBtn.setGraphic(FxIcons.icon(FxIcons.Kind.CLOSE, 13, "#64748B"));
            clearBtn.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-padding: 4;");
            clearBtn.setVisible(false);
            clearBtn.setManaged(false);
            clearBtn.setOnAction(e -> field.clear());

            field.textProperty().addListener((obs, oldV, newV) -> {
                boolean has = newV != null && !newV.isEmpty();
                clearBtn.setVisible(has);
                clearBtn.setManaged(has);
            });

            getChildren().addAll(searchIcon, field, clearBtn);
        }

        public TextField getField() {
            return field;
        }

        public String getText() {
            return field.getText() == null ? "" : field.getText().trim();
        }
    }

    /**
     * Semantic status pill with colored dot + text (never color-only).
     */
    public static HBox statusBadge(String rawStatus) {
        String s = rawStatus == null ? "UNKNOWN" : rawStatus.trim().toUpperCase(Locale.ROOT);
        String styleClass;
        String dotColor;
        switch (s) {
            case "ACTIVE", "APPROVED", "PAID", "SETTLED", "LOGIN", "APPROVE", "CREATE" -> {
                styleClass = "status-ok";
                dotColor = "#10B981";
            }
            case "PENDING", "UNPAID", "ISSUED", "UPDATE", "TOP_GENERATE", "1ST" -> {
                styleClass = (s.equals("ISSUED") || s.equals("TOP_GENERATE")) ? "status-info" : "status-warn";
                dotColor = (s.equals("ISSUED") || s.equals("TOP_GENERATE")) ? "#2563EB" : "#D97706";
            }
            case "REJECTED", "OVERDUE", "DELETE", "DELETE_TOP", "2ND", "3RD" -> {
                styleClass = "status-danger";
                dotColor = "#DC2626";
            }
            case "SUSPENDED", "INACTIVE", "ARCHIVED", "LOGOUT" -> {
                styleClass = "status-muted";
                dotColor = "#64748B";
            }
            default -> {
                styleClass = "status-info";
                dotColor = "#2563EB";
            }
        }

        Circle dot = new Circle(3.5, Color.web(dotColor));
        Label text = new Label(s);
        text.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: inherit;");

        HBox pill = new HBox(6, dot, text);
        pill.setAlignment(Pos.CENTER);
        pill.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        pill.getStyleClass().addAll("status-pill", styleClass);
        return pill;
    }

    public static <T> void applyStatusCellFactory(TableColumn<T, String> col) {
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isBlank()) {
                    setGraphic(null);
                    setText(null);
                } else {
                    setText(null);
                    setGraphic(statusBadge(item));
                }
            }
        });
    }

    public static <T> void applyMonoCellFactory(TableColumn<T, String> col, boolean rightAlign) {
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setAlignment(rightAlign ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
                    setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 12.5px;");
                }
            }
        });
    }

    public static VBox emptyState(FxIcons.Kind iconKind, String titleText, String subtitleText, Button action) {
        VBox box = new VBox(8);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(36, 20, 36, 20));

        StackPane circle = new StackPane(FxIcons.icon(iconKind, 24, "#64748B"));
        circle.setMinSize(52, 52);
        circle.setPrefSize(52, 52);
        circle.setMaxSize(52, 52);
        circle.setStyle("-fx-background-color: #F1F5F9; -fx-background-radius: 999px;");

        Label title = new Label(titleText);
        title.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        Label sub = new Label(subtitleText);
        sub.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #64748B;");
        sub.setWrapText(true);
        sub.setMaxWidth(360);
        sub.setAlignment(Pos.CENTER);

        box.getChildren().addAll(circle, title, sub);
        if (action != null) {
            VBox.setMargin(action, new Insets(6, 0, 0, 0));
            box.getChildren().add(action);
        }
        return box;
    }

    public static Image loadFxImage(String imageName) {
        BufferedImage buf = Images.load(imageName);
        if (buf == null) {
            return null;
        }
        int width = buf.getWidth();
        int height = buf.getHeight();
        WritableImage fxImage = new WritableImage(width, height);
        var pixelWriter = fxImage.getPixelWriter();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                pixelWriter.setArgb(x, y, buf.getRGB(x, y));
            }
        }
        return fxImage;
    }

    public static Node badgeView(double size) {
        Image img = loadFxImage(Images.BADGE);
        if (img != null) {
            ImageView iv = new ImageView(img);
            iv.setFitHeight(size);
            iv.setPreserveRatio(true);
            iv.setSmooth(true);
            return iv;
        }
        Label fallback = new Label("LTO");
        fallback.setMinSize(size, size);
        fallback.setPrefSize(size, size);
        fallback.setAlignment(Pos.CENTER);
        fallback.setStyle("-fx-background-color: #0038A8; -fx-background-radius: 999px; "
                + "-fx-border-color: #FCD116; -fx-border-width: 2px; -fx-border-radius: 999px; "
                + "-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: " + Math.max(10, (int) (size * 0.28)) + "px;");
        return fallback;
    }

    public static boolean confirmDialog(Window owner, String title, String message,
                                        String confirmLabel, boolean danger) {
        Stage dialog = new Stage();
        dialog.initOwner(owner);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setResizable(false);
        dialog.setTitle(title);

        final boolean[] confirmed = {false};

        VBox root = new VBox(16);
        root.setPadding(new Insets(22));
        root.setStyle("-fx-background-color: #FFFFFF;");
        root.setPrefWidth(430);

        HBox head = new HBox(12);
        head.setAlignment(Pos.CENTER_LEFT);
        StackPane ic = new StackPane(FxIcons.icon(
                danger ? FxIcons.Kind.ALERT : FxIcons.Kind.INFO, 20,
                danger ? "#DC2626" : "#0038A8"));
        ic.setMinSize(40, 40);
        ic.setPrefSize(40, 40);
        ic.setStyle("-fx-background-color: " + (danger ? "#FEF2F2" : "#EFF6FF") + "; -fx-background-radius: 10px;");

        Label lblTitle = new Label(title);
        lblTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        lblTitle.setWrapText(true);
        head.getChildren().addAll(ic, lblTitle);

        Label lblMsg = new Label(message);
        lblMsg.setStyle("-fx-font-size: 13px; -fx-text-fill: #475569;");
        lblMsg.setWrapText(true);

        HBox footer = new HBox(10);
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button cancel = secondaryButton("Cancel", null);
        Button ok = danger ? dangerButton(confirmLabel, null) : primaryButton(confirmLabel, null);
        cancel.setOnAction(e -> dialog.close());
        ok.setOnAction(e -> {
            confirmed[0] = true;
            dialog.close();
        });
        footer.getChildren().addAll(cancel, ok);

        root.getChildren().addAll(head, lblMsg, footer);

        Scene scene = new Scene(root);
        applyStylesheet(scene);
        dialog.setScene(scene);
        dialog.showAndWait();
        return confirmed[0];
    }

    public static Optional<String> inputDialog(Window owner, String title, String message,
                                               String prompt, String confirmLabel, boolean multiline) {
        Stage dialog = new Stage();
        dialog.initOwner(owner);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setResizable(false);
        dialog.setTitle(title);

        final String[] result = {null};

        VBox root = new VBox(14);
        root.setPadding(new Insets(22));
        root.setStyle("-fx-background-color: #FFFFFF;");
        root.setPrefWidth(460);

        Label lblTitle = new Label(title);
        lblTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        Label lblMsg = new Label(message);
        lblMsg.setStyle("-fx-font-size: 13px; -fx-text-fill: #475569;");
        lblMsg.setWrapText(true);

        Label lblErr = new Label();
        lblErr.getStyleClass().add("banner-error");
        lblErr.setVisible(false);
        lblErr.setManaged(false);
        lblErr.setWrapText(true);

        Control inputCtrl;
        if (multiline) {
            TextArea ta = new TextArea();
            ta.setPromptText(prompt);
            ta.setPrefRowCount(3);
            ta.setWrapText(true);
            ta.getStyleClass().add("field-input");
            inputCtrl = ta;
        } else {
            TextField tf = new TextField();
            tf.setPromptText(prompt);
            tf.getStyleClass().add("field-input");
            inputCtrl = tf;
        }

        HBox footer = new HBox(10);
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button cancel = secondaryButton("Cancel", null);
        Button ok = primaryButton(confirmLabel, FxIcons.Kind.CHECK);
        cancel.setOnAction(e -> dialog.close());
        ok.setOnAction(e -> {
            String val = (inputCtrl instanceof TextArea ta)
                    ? ta.getText()
                    : ((TextField) inputCtrl).getText();
            if (val == null || val.trim().isEmpty()) {
                lblErr.setText("This field is required.");
                lblErr.setVisible(true);
                lblErr.setManaged(true);
                return;
            }
            result[0] = val.trim();
            dialog.close();
        });
        footer.getChildren().addAll(cancel, ok);

        root.getChildren().addAll(lblTitle, lblMsg, lblErr, inputCtrl, footer);

        Scene scene = new Scene(root);
        applyStylesheet(scene);
        dialog.setScene(scene);
        dialog.showAndWait();
        return Optional.ofNullable(result[0]);
    }

    public static void showDetailModal(Window owner, String title, Node content, double width, double height) {
        Stage dialog = new Stage();
        dialog.initOwner(owner);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setTitle(title);

        VBox root = new VBox(14);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #FFFFFF;");
        root.setPrefSize(width, height);

        Label lblTitle = new Label(title);
        lblTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        VBox.setVgrow(content, Priority.ALWAYS);

        HBox footer = new HBox();
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button close = secondaryButton("Close", null);
        close.setOnAction(e -> dialog.close());
        footer.getChildren().add(close);

        root.getChildren().addAll(lblTitle, content, footer);

        Scene scene = new Scene(root);
        applyStylesheet(scene);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    public static void applyStylesheet(Scene scene) {
        var url = FxComponents.class.getResource("/tvmis_villegas/fx/styles/tvmis.css");
        if (url != null) {
            scene.getStylesheets().add(url.toExternalForm());
        }
    }
}

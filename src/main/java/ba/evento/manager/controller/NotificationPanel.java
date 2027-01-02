package ba.evento.manager.controller;

import ba.evento.manager.model.Notification;
import ba.evento.manager.util.Icons;
import ba.evento.manager.util.Theme;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;

import java.util.List;

final class NotificationPanel {

    private static final double WIDTH = 360;

    private final Popup popup = new Popup();
    private final Node anchor;
    private final Runnable onSelect;

    NotificationPanel(Node anchor, Runnable onSelect) {
        this.anchor = anchor;
        this.onSelect = onSelect;
        // bez autoHide: on bi zatvorio meni pri pritisku na zvonce, a isti klik bi ga onda ponovo otvorio
        popup.setAutoHide(false);
        popup.setHideOnEscape(true);
        popup.setAutoFix(true);
    }

    void toggle(List<Notification> notifications) {
        if (popup.isShowing()) {
            popup.hide();
            return;
        }
        popup.getContent().setAll(build(notifications));
        Bounds button = anchor.localToScreen(anchor.getBoundsInLocal());
        popup.show(anchor, button.getMaxX() - WIDTH, button.getMaxY() + 8);
    }

    void hide() {
        popup.hide();
    }

    private VBox build(List<Notification> notifications) {
        Label title = new Label("Obavijesti");
        title.getStyleClass().add("card-title");
        title.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(title, Priority.ALWAYS);
        HBox header = new HBox(8, title);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("notification-header");
        if (!notifications.isEmpty()) {
            Label count = new Label(String.valueOf(notifications.size()));
            count.getStyleClass().add("badge");
            header.getChildren().add(count);
        }

        VBox panel = new VBox(header);
        panel.getStyleClass().addAll("root", "notification-panel");
        panel.setPrefWidth(WIDTH);
        panel.setMaxWidth(WIDTH);
        if (notifications.isEmpty()) {
            panel.getChildren().add(emptyState());
        } else {
            VBox list = new VBox();
            notifications.forEach(n -> list.getChildren().add(row(n)));
            ScrollPane scroll = new ScrollPane(list);
            scroll.setFitToWidth(true);
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scroll.setMaxHeight(360);
            scroll.getStyleClass().add("notification-list");
            panel.getChildren().add(scroll);
        }
        Theme.apply(panel);
        return panel;
    }

    private HBox row(Notification notification) {
        String[] parts = notification.text().split(": ", 2);
        Label heading = new Label(parts[0]);
        heading.getStyleClass().add("row-title");
        VBox text = new VBox(2, heading);
        if (parts.length > 1) {
            Label detail = new Label(parts[1]);
            detail.getStyleClass().add("muted");
            detail.setWrapText(true);
            text.getChildren().add(detail);
        }
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox row = new HBox(12, icon("calendar"), text);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("notification-row");
        row.setOnMouseClicked(e -> {
            hide();
            onSelect.run();
        });
        return row;
    }

    private static VBox emptyState() {
        Label text = new Label("Nema novih obavijesti");
        text.getStyleClass().add("muted");
        VBox box = new VBox(10, icon("bell"), text);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("notification-empty");
        return box;
    }

    private static StackPane icon(String name) {
        StackPane icon = new StackPane(Icons.of(name, 18));
        icon.getStyleClass().add("stat-icon");
        icon.setMinSize(38, 38);
        icon.setMaxSize(38, 38);
        return icon;
    }
}

package ba.evento.manager.controller;

import ba.evento.manager.util.Theme;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.function.Supplier;

final class SimpleForm {

    private final Dialog<ButtonType> dialog = new Dialog<>();
    private final GridPane grid = new GridPane();
    private final Label error = new Label();
    private int row;

    SimpleForm(String title, Window owner) {
        dialog.setTitle(title);
        dialog.setHeaderText(null);
        if (owner != null) {
            dialog.initOwner(owner);
        }
        grid.setHgap(12);
        grid.setVgap(10);
        error.getStyleClass().add("form-error");
        error.setWrapText(true);
        error.setVisible(false);
        error.setManaged(false);
        VBox box = new VBox(10, grid, error);
        box.setPadding(new Insets(16));
        box.setPrefWidth(420);
        dialog.getDialogPane().setContent(box);
        Theme.apply(dialog.getDialogPane());
    }

    <T extends Node> T add(String label, T field) {
        grid.add(new Label(label), 0, row);
        grid.add(field, 1, row);
        GridPane.setHgrow(field, Priority.ALWAYS);
        row++;
        return field;
    }

    void addNote(String text) {
        Label note = new Label(text);
        note.getStyleClass().add("muted");
        grid.add(note, 0, row++, 2, 1);
    }


    boolean showAndConfirm(String okText, Supplier<String> validator) {
        ButtonType ok = new ButtonType(okText, ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(ok, new ButtonType("Odustani", ButtonBar.ButtonData.CANCEL_CLOSE));
        dialog.getDialogPane().lookupButton(ok).addEventFilter(ActionEvent.ACTION, e -> {
            String message = validator.get();
            if (message != null) {
                error.setText(message);
                error.setVisible(true);
                error.setManaged(true);
                dialog.getDialogPane().getScene().getWindow().sizeToScene();
                e.consume();
            }
        });
        return dialog.showAndWait().filter(b -> b == ok).isPresent();
    }

    static int parseQty(String text) {
        try {
            int value = Integer.parseInt(text == null ? "" : text.trim());
            return value < 0 ? -1 : value;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}

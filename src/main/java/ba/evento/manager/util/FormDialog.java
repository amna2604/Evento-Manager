package ba.evento.manager.util;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.function.Supplier;


public final class FormDialog {

    private final Dialog<ButtonType> dialog = new Dialog<>();
    private final GridPane grid = new GridPane();
    private final Label errorLabel = new Label();
    private int row;

    public FormDialog(String title, Window owner) {
        dialog.setTitle(title);
        if (owner != null) {
            dialog.initOwner(owner);
        }
        grid.setHgap(14);
        grid.setVgap(12);
        ColumnConstraints labels = new ColumnConstraints();
        labels.setMinWidth(110);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        fields.setMinWidth(260);
        grid.getColumnConstraints().addAll(labels, fields);

        Label heading = new Label(title);
        heading.getStyleClass().add("dialog-title");
        errorLabel.getStyleClass().add("form-error");
        errorLabel.setWrapText(true);
        errorLabel.setManaged(false);
        errorLabel.setVisible(false);

        VBox box = new VBox(16, heading, grid, errorLabel);
        box.setPadding(new Insets(6, 4, 0, 4));
        dialog.getDialogPane().setContent(box);
        Theme.apply(dialog.getDialogPane());
    }

    public <T extends Node> T add(String label, T field) {
        Label l = new Label(label);
        l.getStyleClass().add("form-label");
        grid.add(l, 0, row);
        grid.add(field, 1, row);
        row++;
        return field;
    }

    public void addNote(String text) {
        Label note = new Label(text);
        note.getStyleClass().add("muted");
        note.setWrapText(true);
        grid.add(note, 0, row, 2, 1);
        row++;
    }

    public boolean showAndConfirm(String okText, Supplier<String> validator) {
        ButtonType ok = new ButtonType(okText, ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ok, new ButtonType("Odustani", ButtonBar.ButtonData.CANCEL_CLOSE));
        Button okButton = (Button) dialog.getDialogPane().lookupButton(ok);
        okButton.getStyleClass().add("primary");
        okButton.addEventFilter(ActionEvent.ACTION, event -> {
            String error = validator.get();
            if (error != null) {
                errorLabel.setText(error);
                errorLabel.setManaged(true);
                errorLabel.setVisible(true);
                // prozor se povećava za poruku, inače prekrije dugmad na dnu
                dialog.getDialogPane().getScene().getWindow().sizeToScene();
                event.consume();
            }
        });
        return dialog.showAndWait().filter(b -> b == ok).isPresent();
    }
}

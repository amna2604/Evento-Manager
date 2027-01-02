package ba.evento.manager.controller;

import ba.evento.manager.util.DataAccessException;
import ba.evento.manager.util.Dialogs;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Window;

import java.util.function.Consumer;
import java.util.function.Function;

final class TableActions {

    private TableActions() {
    }

    static <S> void text(TableColumn<S, String> column, Function<S, String> getter) {
        column.setCellValueFactory(c -> {
            String value = getter.apply(c.getValue());
            return new ReadOnlyStringWrapper(value == null || value.isBlank() ? "-" : value);
        });
    }

    static <S> void withSelected(TableView<S> table, Consumer<S> action) {
        S selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(window(table), "Izbor", "Prvo izaberite red u tabeli.");
        } else {
            action.accept(selected);
        }
    }

    static void save(TableView<?> table, String databaseError, Runnable write, Runnable reload) {
        Dialogs.run(window(table), () -> {
            try {
                write.run();
            } catch (DataAccessException e) {
                throw new IllegalArgumentException(databaseError);
            }
            reload.run();
        });
    }

    static void delete(TableView<?> table, String what, String name, Runnable delete, Runnable reload) {
        if (Dialogs.confirm(window(table), "Brisanje", "Obrisati " + what + " \"" + name + "\"?")) {
            save(table, "\"" + name + "\" se koristi u drugim podacima i ne može se obrisati.", delete, reload);
        }
    }

    static Window window(TableView<?> table) {
        return table.getScene() == null ? null : table.getScene().getWindow();
    }
}

package ba.evento.manager.controller;

import ba.evento.manager.dao.CityDao;
import ba.evento.manager.model.City;
import ba.evento.manager.util.FormDialog;
import ba.evento.manager.util.Validators;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class CitiesTabController {

    @FXML
    private TableView<City> table;
    @FXML
    private TableColumn<City, String> nameColumn;

    private final CityDao cityDao = new CityDao();

    @FXML
    private void initialize() {
        TableActions.text(nameColumn, City::name);
        reload();
    }

    private void reload() {
        table.getItems().setAll(cityDao.findAll());
    }

    @FXML
    private void onNew() {
        edit(null);
    }

    @FXML
    private void onEdit() {
        TableActions.withSelected(table, this::edit);
    }

    @FXML
    private void onDelete() {
        TableActions.withSelected(table, city ->
                TableActions.delete(table, "grad", city.name(), () -> cityDao.delete(city.id()), this::reload));
    }

    private void edit(City existing) {
        FormDialog form = new FormDialog(existing == null ? "Novi grad" : "Preimenovanje grada", TableActions.window(table));
        TextField name = form.add("Naziv", new TextField(existing == null ? "" : existing.name()));
        name.setPromptText("npr. Zenica");
        if (!form.showAndConfirm("Spremi", () -> Validators.cityNameError(name.getText()))) {
            return;
        }
        String nameText = Validators.normalize(name.getText());
        TableActions.save(table, "Grad s tim nazivom već postoji.", () -> {
            if (existing == null) {
                cityDao.insert(nameText);
            } else {
                cityDao.update(existing.id(), nameText);
            }
        }, this::reload);
    }
}

package ba.evento.manager.controller;

import ba.evento.manager.dao.ClientDao;
import ba.evento.manager.model.Client;
import ba.evento.manager.util.FormDialog;
import ba.evento.manager.util.Validators;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class ClientsTabController {

    @FXML
    private TableView<Client> table;
    @FXML
    private TableColumn<Client, String> nameColumn;
    @FXML
    private TableColumn<Client, String> contactColumn;

    private final ClientDao clientDao = new ClientDao();

    @FXML
    private void initialize() {
        TableActions.text(nameColumn, Client::name);
        TableActions.text(contactColumn, Client::contact);
        reload();
    }

    private void reload() {
        table.getItems().setAll(clientDao.findAll());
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
        TableActions.withSelected(table, client ->
                TableActions.delete(table, "klijenta", client.name(), () -> clientDao.delete(client.id()), this::reload));
    }

    private void edit(Client existing) {
        FormDialog form = new FormDialog(existing == null ? "Novi klijent" : "Izmjena klijenta", TableActions.window(table));
        TextField name = form.add("Naziv", new TextField(existing == null ? "" : existing.name()));
        name.setPromptText("npr. Konzum");
        TextField contact = form.add("Kontakt", new TextField(existing == null ? "" : existing.contact()));
        if (!form.showAndConfirm("Spremi", () -> Validators.clientNameError(name.getText()))) {
            return;
        }
        String nameText = Validators.normalize(name.getText());
        String contactText = Validators.isBlank(contact.getText()) ? null : contact.getText().trim();
        TableActions.save(table, "Klijent s tim nazivom već postoji.", () -> {
            if (existing == null) {
                clientDao.insert(nameText, contactText);
            } else {
                clientDao.update(existing.id(), nameText, contactText);
            }
        }, this::reload);
    }
}

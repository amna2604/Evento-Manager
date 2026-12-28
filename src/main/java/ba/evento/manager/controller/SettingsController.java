package ba.evento.manager.controller;

import ba.evento.manager.Main;
import ba.evento.manager.dao.CityDao;
import ba.evento.manager.dao.ClientDao;
import ba.evento.manager.dao.ProductDao;
import ba.evento.manager.dao.UserDao;
import ba.evento.manager.model.City;
import ba.evento.manager.model.Client;
import ba.evento.manager.model.Product;
import ba.evento.manager.model.Role;
import ba.evento.manager.model.User;
import ba.evento.manager.service.AuthService;
import ba.evento.manager.service.BackupService;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.DataAccessException;
import ba.evento.manager.util.Dialogs;
import ba.evento.manager.util.FormDialog;
import ba.evento.manager.util.PasswordHasher;
import ba.evento.manager.util.Theme;
import ba.evento.manager.util.Validators;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Supplier;

public class SettingsController {

    @FXML
    private TabPane tabs;
    @FXML
    private Tab usersTab;
    @FXML
    private Tab clientsTab;
    @FXML
    private Tab productsTab;
    @FXML
    private Tab citiesTab;
    @FXML
    private Tab databaseTab;
    @FXML
    private RadioButton lightRadio;
    @FXML
    private RadioButton darkRadio;
    @FXML
    private ToggleGroup themeGroup;
    @FXML
    private Label accountInfo;
    @FXML
    private PasswordField oldPassword;
    @FXML
    private PasswordField newPassword;
    @FXML
    private PasswordField repeatPassword;
    @FXML
    private Label backupInfo;

    private final UserDao userDao = new UserDao();
    private final ClientDao clientDao = new ClientDao();
    private final ProductDao productDao = new ProductDao();
    private final CityDao cityDao = new CityDao();
    private final BackupService backupService = new BackupService();

    @FXML
    private void initialize() {
        (Theme.isDark() ? darkRadio : lightRadio).setSelected(true);
        themeGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            Theme.setDark(now == darkRadio);
            Theme.apply(tabs.getScene().getRoot());
        });

        User user = Session.user();
        accountInfo.setText(user.fullName() + "\nKorisničko ime: " + user.username() + "\nUloga: "
                + user.role().label() + (user.cityName() != null ? "\nGrad: " + user.cityName() : ""));

        if (Session.isManager()) {
            buildUsersTab();
            buildClientsTab();
            buildProductsTab();
            buildCitiesTab();
            backupInfo.setText("Backup se po defaultu čuva u folderu: "
                    + ba.evento.manager.util.AppPaths.backupDir());
        } else {
            tabs.getTabs().removeAll(usersTab, clientsTab, productsTab, citiesTab, databaseTab);
        }
    }

    // --- moj racun ---

    @FXML
    private void onChangePassword() {
        Dialogs.run(tabs.getScene().getWindow(), () -> {
            if (!newPassword.getText().equals(repeatPassword.getText())) {
                throw new IllegalArgumentException("Nova lozinka i ponovljena lozinka se ne poklapaju.");
            }
            new AuthService().changePassword(Session.user(), oldPassword.getText(), newPassword.getText());
            // korisnik u sesiji ima stari hash, pa se ponovo ucitava
            userDao.findById(Session.user().id()).ifPresent(Session::start);
            oldPassword.clear();
            newPassword.clear();
            repeatPassword.clear();
            Dialogs.info(tabs.getScene().getWindow(), "Lozinka", "Lozinka je uspješno promijenjena.");
        });
    }

    // --- backup ---

    @FXML
    private void onBackup() {
        Dialogs.run(tabs.getScene().getWindow(), () -> {
            Path file = backupService.backupToDefaultFolder();
            Dialogs.info(tabs.getScene().getWindow(), "Backup", "Backup je napravljen:\n" + file);
        });
    }

    @FXML
    private void onBackupAs() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Sačuvaj backup");
        chooser.setInitialFileName("evento-backup.sql");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQL skripta", "*.sql"));
        File file = chooser.showSaveDialog(tabs.getScene().getWindow());
        if (file != null) {
            Dialogs.run(tabs.getScene().getWindow(), () -> {
                backupService.backupTo(file.toPath());
                Dialogs.info(tabs.getScene().getWindow(), "Backup", "Backup je napravljen:\n" + file);
            });
        }
    }

    // --- korisnici ---

    private void buildUsersTab() {
        TableView<User> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getColumns().add(column("Ime i prezime", User::fullName));
        table.getColumns().add(column("Korisničko ime", User::username));
        table.getColumns().add(column("Uloga", u -> u.role().label()));
        table.getColumns().add(column("Grad", u -> u.cityName() == null ? "-" : u.cityName()));
        table.getColumns().add(column("Status", u -> u.active() ? "Aktivan" : "Deaktiviran"));
        Runnable reload = () -> table.getItems().setAll(userDao.findAll());
        reload.run();

        Button add = button("Novi korisnik", "primary", () -> editUser(null, reload));
        Button edit = button("Izmijeni", "secondary", () -> {
            User selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                editUser(selected, reload);
            }
        });
        Button reset = button("Resetuj lozinku", "secondary", () -> {
            User selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                resetPassword(selected);
            }
        });
        usersTab.setContent(pane(table, add, edit, reset));
    }

    private void editUser(User existing, Runnable reload) {
        FormDialog form = new FormDialog(existing == null ? "Novi korisnik" : "Izmjena korisnika",
                tabs.getScene().getWindow());
        TextField fullName = form.add("Ime i prezime", new TextField(existing == null ? "" : existing.fullName()));
        TextField username = form.add("Korisničko ime", new TextField(existing == null ? "" : existing.username()));
        username.setDisable(existing != null);
        PasswordField password = new PasswordField();
        if (existing == null) {
            form.add("Lozinka", password);
        }
        ComboBox<Role> role = form.add("Uloga", new ComboBox<>());
        role.getItems().setAll(Role.values());
        role.setValue(existing == null ? Role.KOORDINATOR : existing.role());
        ComboBox<City> city = form.add("Grad", new ComboBox<>());
        city.getItems().setAll(cityDao.findAll());
        if (existing != null && existing.cityId() != null) {
            city.getItems().stream().filter(c -> c.id() == existing.cityId()).findFirst().ifPresent(city::setValue);
        }
        CheckBox active = form.add("Status", new CheckBox("Aktivan"));
        active.setSelected(existing == null || existing.active());
        role.setMaxWidth(Double.MAX_VALUE);
        city.setMaxWidth(Double.MAX_VALUE);
        form.addNote("Koordinator mora imati dodijeljen grad. Menadžer vidi sve gradove.");

        boolean ok = form.showAndConfirm("Spremi", () -> {
            if (Validators.isBlank(fullName.getText())) {
                return "Unesite ime i prezime.";
            }
            if (existing == null && !Validators.isValidUsername(username.getText().trim())) {
                return "Korisničko ime: 3-30 znakova, mala slova, brojevi, tačka i donja crta.";
            }
            if (existing == null && Validators.passwordError(password.getText()) != null) {
                return Validators.passwordError(password.getText());
            }
            if (role.getValue() == Role.KOORDINATOR && city.getValue() == null) {
                return "Koordinatoru je potrebno dodijeliti grad.";
            }
            if (existing != null && existing.id() == Session.user().id() && !active.isSelected()) {
                return "Ne možete deaktivirati vlastiti račun.";
            }
            return null;
        });
        if (!ok) {
            return;
        }
        Long cityId = role.getValue() == Role.MENADZER && city.getValue() == null ? null
                : city.getValue() == null ? null : city.getValue().id();
        Dialogs.run(tabs.getScene().getWindow(), () -> {
            try {
                if (existing == null) {
                    userDao.insert(username.getText().trim(), PasswordHasher.hash(password.getText()),
                            fullName.getText().trim(), role.getValue(), cityId);
                } else {
                    userDao.update(existing.id(), fullName.getText().trim(), role.getValue(), cityId, active.isSelected());
                }
            } catch (DataAccessException e) {
                throw new IllegalArgumentException("Korisničko ime \"" + username.getText().trim() + "\" već postoji.");
            }
            reload.run();
        });
    }

    private void resetPassword(User user) {
        FormDialog form = new FormDialog("Nova lozinka za " + user.fullName(), tabs.getScene().getWindow());
        PasswordField password = form.add("Nova lozinka", new PasswordField());
        if (form.showAndConfirm("Postavi", () -> Validators.passwordError(password.getText()))) {
            Dialogs.run(tabs.getScene().getWindow(), () -> {
                userDao.updatePassword(user.id(), PasswordHasher.hash(password.getText()));
                Dialogs.info(tabs.getScene().getWindow(), "Lozinka", "Lozinka je promijenjena.");
            });
        }
    }

    // --- sifrarnici ---

    private void buildClientsTab() {
        TableView<Client> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getColumns().add(column("Klijent", Client::name));
        table.getColumns().add(column("Kontakt", c -> c.contact() == null ? "-" : c.contact()));
        Runnable reload = () -> table.getItems().setAll(clientDao.findAll());
        reload.run();

        Button add = button("Novi klijent", "primary", () -> editClient(null, reload));
        Button edit = button("Izmijeni", "secondary", () -> {
            Client selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                editClient(selected, reload);
            }
        });
        Button delete = button("Obriši", "secondary", () -> {
            Client selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                deleteWithCheck("klijenta", selected.name(), () -> clientDao.delete(selected.id()), reload);
            }
        });
        clientsTab.setContent(pane(table, add, edit, delete));
    }

    private void editClient(Client existing, Runnable reload) {
        FormDialog form = new FormDialog(existing == null ? "Novi klijent" : "Izmjena klijenta", tabs.getScene().getWindow());
        TextField name = form.add("Naziv", new TextField(existing == null ? "" : existing.name()));
        TextField contact = form.add("Kontakt", new TextField(existing == null || existing.contact() == null ? "" : existing.contact()));
        if (form.showAndConfirm("Spremi", () -> Validators.isBlank(name.getText()) ? "Unesite naziv klijenta." : null)) {
            String contactText = Validators.isBlank(contact.getText()) ? null : contact.getText().trim();
            save(() -> {
                if (existing == null) {
                    clientDao.insert(name.getText().trim(), contactText);
                } else {
                    clientDao.update(existing.id(), name.getText().trim(), contactText);
                }
            }, "Klijent s tim nazivom već postoji.", reload);
        }
    }

    private void buildProductsTab() {
        TableView<Product> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getColumns().add(column("Proizvod", Product::name));
        table.getColumns().add(column("Klijent", p -> p.clientName() == null ? "-" : p.clientName()));
        Runnable reload = () -> table.getItems().setAll(productDao.findAll());
        reload.run();

        Button add = button("Novi proizvod", "primary", () -> editProduct(null, reload));
        Button edit = button("Izmijeni", "secondary", () -> {
            Product selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                editProduct(selected, reload);
            }
        });
        Button delete = button("Obriši", "secondary", () -> {
            Product selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                deleteWithCheck("proizvod", selected.name(), () -> productDao.delete(selected.id()), reload);
            }
        });
        productsTab.setContent(pane(table, add, edit, delete));
    }

    private void editProduct(Product existing, Runnable reload) {
        FormDialog form = new FormDialog(existing == null ? "Novi proizvod" : "Izmjena proizvoda", tabs.getScene().getWindow());
        TextField name = form.add("Naziv", new TextField(existing == null ? "" : existing.name()));
        ComboBox<Client> client = form.add("Klijent", new ComboBox<>());
        client.setMaxWidth(Double.MAX_VALUE);
        client.getItems().setAll(clientDao.findAll());
        if (existing != null && existing.clientId() != null) {
            client.getItems().stream().filter(c -> c.id() == existing.clientId()).findFirst().ifPresent(client::setValue);
        }
        if (form.showAndConfirm("Spremi", () -> Validators.isBlank(name.getText()) ? "Unesite naziv proizvoda." : null)) {
            Long clientId = client.getValue() == null ? null : client.getValue().id();
            save(() -> {
                if (existing == null) {
                    productDao.insert(name.getText().trim(), clientId, 0);
                } else {
                    productDao.update(existing.id(), name.getText().trim(), clientId);
                }
            }, "Proizvod nije moguće spremiti.", reload);
        }
    }

    private void buildCitiesTab() {
        TableView<City> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getColumns().add(column("Grad", City::name));
        Runnable reload = () -> table.getItems().setAll(cityDao.findAll());
        reload.run();

        Button add = button("Novi grad", "primary", () ->
                Dialogs.prompt(tabs.getScene().getWindow(), "Novi grad", "Naziv grada:", "").ifPresent(name -> {
                    if (!Validators.isBlank(name)) {
                        save(() -> cityDao.insert(name.trim()), "Grad s tim nazivom već postoji.", reload);
                    }
                }));
        Button edit = button("Preimenuj", "secondary", () -> {
            City selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                Dialogs.prompt(tabs.getScene().getWindow(), "Preimenovanje", "Naziv grada:", selected.name())
                        .ifPresent(name -> {
                            if (!Validators.isBlank(name)) {
                                save(() -> cityDao.update(selected.id(), name.trim()), "Grad s tim nazivom već postoji.", reload);
                            }
                        });
            }
        });
        Button delete = button("Obriši", "secondary", () -> {
            City selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                deleteWithCheck("grad", selected.name(), () -> cityDao.delete(selected.id()), reload);
            }
        });
        citiesTab.setContent(pane(table, add, edit, delete));
    }

    // --- pomocne metode ---

    private void save(Runnable action, String duplicateMessage, Runnable reload) {
        Dialogs.run(tabs.getScene().getWindow(), () -> {
            try {
                action.run();
            } catch (DataAccessException e) {
                throw new IllegalArgumentException(duplicateMessage);
            }
            reload.run();
        });
    }

    private void deleteWithCheck(String what, String name, Runnable delete, Runnable reload) {
        if (!Dialogs.confirm(tabs.getScene().getWindow(), "Brisanje", "Obrisati " + what + " \"" + name + "\"?")) {
            return;
        }
        Dialogs.run(tabs.getScene().getWindow(), () -> {
            try {
                delete.run();
            } catch (DataAccessException e) {
                throw new IllegalArgumentException("\"" + name + "\" se koristi u drugim podacima i ne može se obrisati.");
            }
            reload.run();
        });
    }

    private static <S> TableColumn<S, String> column(String title, java.util.function.Function<S, String> getter) {
        TableColumn<S, String> column = new TableColumn<>(title);
        column.setCellValueFactory(c -> new ReadOnlyStringWrapper(getter.apply(c.getValue())));
        return column;
    }

    private static Button button(String text, String style, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add(style);
        button.setOnAction(e -> action.run());
        return button;
    }

    private static VBox pane(TableView<?> table, Button... buttons) {
        HBox bar = new HBox(8, buttons);
        VBox box = new VBox(10, bar, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.setPadding(new Insets(14));
        box.getStyleClass().add("tab-content");
        return box;
    }
}

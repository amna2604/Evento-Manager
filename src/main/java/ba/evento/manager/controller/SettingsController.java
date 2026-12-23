package ba.evento.manager.controller;

import ba.evento.manager.dao.CityDao;
import ba.evento.manager.dao.UserDao;
import ba.evento.manager.model.City;
import ba.evento.manager.model.Role;
import ba.evento.manager.model.User;
import ba.evento.manager.service.BackupService;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.AppPaths;
import ba.evento.manager.util.DataAccessException;
import ba.evento.manager.util.Dialogs;
import ba.evento.manager.util.FormDialog;
import ba.evento.manager.util.PasswordHasher;
import ba.evento.manager.util.Validators;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Path;

public class SettingsController {

    @FXML
    private TabPane tabs;
    @FXML
    private Tab usersTab;
    @FXML
    private Tab databaseTab;
    @FXML
    private Label backupInfo;

    private final UserDao userDao = new UserDao();
    private final CityDao cityDao = new CityDao();
    private final BackupService backupService = new BackupService();

    @FXML
    private void initialize() {
        if (Session.isManager()) {
            buildUsersTab();
            backupInfo.setText("Backup se po defaultu čuva u folderu: " + AppPaths.backupDir());
        } else {
            tabs.getTabs().removeAll(usersTab, databaseTab);
        }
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
        Long cityId = city.getValue() == null ? null : city.getValue().id();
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

    // --- pomocne metode ---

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
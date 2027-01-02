package ba.evento.manager.controller;

import ba.evento.manager.dao.CityDao;
import ba.evento.manager.dao.UserDao;
import ba.evento.manager.model.City;
import ba.evento.manager.model.Role;
import ba.evento.manager.model.User;
import ba.evento.manager.service.ProfilePhotoService;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.Avatars;
import ba.evento.manager.util.Dialogs;
import ba.evento.manager.util.FormDialog;
import ba.evento.manager.util.PasswordHasher;
import ba.evento.manager.util.PhotoPicker;
import ba.evento.manager.util.Validators;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class UserTabController {
    @FXML
    private TableView<User> table;
    @FXML
    private TableColumn<User, String> nameColumn;
    @FXML
    private TableColumn<User, String> usernameColumn;
    @FXML
    private TableColumn<User, String> roleColumn;
    @FXML
    private TableColumn<User, String> cityColumn;
    @FXML
    private TableColumn<User, String> statusColumn;

    private final UserDao userDao = new UserDao();
    private final CityDao cityDao = new CityDao();

    @FXML
    private void initialize() {
        TableActions.text(nameColumn, User::fullName);
        nameColumn.setCellFactory(c -> Avatars.nameCell(User::photo));
        TableActions.text(usernameColumn, User::username);
        TableActions.text(roleColumn, u -> u.role().label());
        TableActions.text(cityColumn, User::cityName);
        TableActions.text(statusColumn, u -> u.active() ? "Aktivan" : "Deaktiviran");
        reload();
    }

    private void reload() {
        table.getItems().setAll(userDao.findAll());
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
    private void onResetPassword() {
        TableActions.withSelected(table, user -> {
            FormDialog form = new FormDialog("Nova lozinka za " + user.fullName(), TableActions.window(table));
            PasswordField password = form.add("Nova lozinka", new PasswordField());
            if (form.showAndConfirm("Postavi", () -> Validators.passwordError(password.getText()))) {
                Dialogs.run(TableActions.window(table), () -> {
                    userDao.updatePassword(user.id(), PasswordHasher.hash(password.getText()));
                    Dialogs.info(TableActions.window(table), "Lozinka", "Lozinka je promijenjena.");
                });
            }
        });
    }

    @FXML
    private void onDelete() {
        TableActions.withSelected(table, this::delete);
    }

    private void delete(User user) {
        // vlastiti račun se ne može obrisati, pa u sistemu uvijek ostaje barem jedan menadžer
        if (user.id() == Session.user().id()) {
            Dialogs.warning(TableActions.window(table), "Ne možete obrisati vlastiti račun.");
            return;
        }
        int open = userDao.countOpenPromotions(user.id());
        String question = "Obrisati korisnika \"" + user.fullName() + "\"? Ova radnja se ne može poništiti.";
        if (open > 0) {
            question += "\n\nBroj planiranih promocija i promocija u toku koje ostaju bez koordinatora: " + open + ".";
        }
        if (Dialogs.confirm(TableActions.window(table), "Brisanje korisnika", question)) {
            Dialogs.run(TableActions.window(table), () -> {
                userDao.delete(user.id());
                new ProfilePhotoService().delete(user.photo());
                reload();
            });
        }
    }

    private void edit(User existing) {
        FormDialog form = new FormDialog(existing == null ? "Novi korisnik" : "Izmjena korisnika",
                TableActions.window(table));
        PhotoPicker photo = form.add("Fotografija *", new PhotoPicker(
                existing == null ? null : existing.photo(), existing == null ? null : existing.fullName()));
        TextField fullName = form.add("Ime i prezime", new TextField(existing == null ? "" : existing.fullName()));
        fullName.setPromptText("npr. Amna Bećak");
        TextField username = form.add("Korisničko ime", new TextField(existing == null ? "" : existing.username()));
        username.setPromptText("npr. amna.becak");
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
        CheckBox active = new CheckBox("Aktivan");
        active.setSelected(existing == null || existing.active());
        if (existing != null) {
            form.add("Status", active);
        }
        role.setMaxWidth(Double.MAX_VALUE);
        city.setMaxWidth(Double.MAX_VALUE);
        form.addNote("Koordinator mora imati dodijeljen grad. Menadžer vidi sve gradove.");

        boolean ok = form.showAndConfirm("Spremi", () -> {
            String nameError = Validators.personNameError(fullName.getText());
            if (nameError != null) {
                return nameError;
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
            if (existing != null && existing.id() == Session.user().id()
                    && (!active.isSelected() || role.getValue() != Role.MENADZER)) {
                return "Ne možete deaktivirati vlastiti račun niti sebi oduzeti ulogu menadžera.";
            }
            return photo.error();
        });
        if (!ok) {
            return;
        }
        String name = Validators.normalize(fullName.getText());
        String login = username.getText().trim();
        Long cityId = city.getValue() == null ? null : city.getValue().id();
        TableActions.save(table, "Korisničko ime \"" + login + "\" već postoji.", () -> photo.save(fileName -> {
            if (existing == null) {
                userDao.insert(login, PasswordHasher.hash(password.getText()), name, role.getValue(), cityId, fileName);
            } else {
                userDao.update(existing.id(), name, role.getValue(), cityId, active.isSelected(), fileName);
            }
        }), () -> {
            reload();
            if (existing != null && existing.id() == Session.user().id()) {
                userDao.findById(existing.id()).ifPresent(Session::start);
                Navigator.refreshUser();
            }
        });
    }
}


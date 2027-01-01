package ba.evento.manager.controller;

import ba.evento.manager.dao.UserDao;
import ba.evento.manager.model.User;
import ba.evento.manager.service.AuthService;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.Dialogs;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.stage.Window;

public class SettingsController {

    @FXML
    private Label accountInfo;
    @FXML
    private PasswordField oldPassword;
    @FXML
    private PasswordField newPassword;
    @FXML
    private PasswordField repeatPassword;

    private final UserDao userDao = new UserDao();

    @FXML
    private void initialize() {
        User user = Session.user();
        accountInfo.setText(user.fullName() + "\nKorisničko ime: " + user.username() + "\nUloga: "
                + user.role().label() + (user.cityName() != null ? "\nGrad: " + user.cityName() : ""));
    }

    @FXML
    private void onChangePassword() {
        Window window = accountInfo.getScene().getWindow();
        Dialogs.run(window, () -> {
            if (!newPassword.getText().equals(repeatPassword.getText())) {
                throw new IllegalArgumentException("Nova lozinka i ponovljena lozinka se ne poklapaju.");
            }
            new AuthService().changePassword(Session.user(), oldPassword.getText(), newPassword.getText());
            userDao.findById(Session.user().id()).ifPresent(Session::start);
            oldPassword.clear();
            newPassword.clear();
            repeatPassword.clear();
            Dialogs.info(window, "Lozinka", "Lozinka je uspješno promijenjena.");
        });
    }
}

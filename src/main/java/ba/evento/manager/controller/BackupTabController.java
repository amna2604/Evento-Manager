package ba.evento.manager.controller;

import ba.evento.manager.service.BackupService;
import ba.evento.manager.util.AppPaths;
import ba.evento.manager.util.Dialogs;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.nio.file.Path;

public class BackupTabController {

    @FXML
    private Label backupInfo;

    private final BackupService backupService = new BackupService();

    @FXML
    private void initialize() {
        backupInfo.setText("Backup se po defaultu čuva u folderu: " + AppPaths.backupDir());
    }

    @FXML
    private void onBackup() {
        Dialogs.run(window(), () -> {
            Path file = backupService.backupToDefaultFolder();
            Dialogs.info(window(), "Backup", "Backup je napravljen:\n" + file);
        });
    }

    @FXML
    private void onBackupAs() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Sačuvaj backup");
        chooser.setInitialFileName("evento-backup.sql");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQL skripta", "*.sql"));
        File file = chooser.showSaveDialog(window());
        if (file != null) {
            Dialogs.run(window(), () -> {
                backupService.backupTo(file.toPath());
                Dialogs.info(window(), "Backup", "Backup je napravljen:\n" + file);
            });
        }
    }

    private Window window() {
        return backupInfo.getScene().getWindow();
    }
}

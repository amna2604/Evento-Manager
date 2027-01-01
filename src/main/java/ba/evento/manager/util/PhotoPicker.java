package ba.evento.manager.util;

import ba.evento.manager.service.ProfilePhotoService;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Path;
import java.util.function.Consumer;

/** Polje forme za obaveznu fotografiju osobe: pregled i dugme za izbor slike. */
public final class PhotoPicker extends HBox {

    private static final double SIZE = 64;

    private final ProfilePhotoService service = new ProfilePhotoService();
    private final StackPane preview = new StackPane();
    private final Label info = new Label("JPG ili PNG");
    private final String existingPhoto;
    private final String fullName;
    private Path chosen;

    public PhotoPicker(String existingPhoto, String fullName) {
        super(14);
        this.existingPhoto = existingPhoto;
        this.fullName = fullName;
        Button choose = new Button(existingPhoto == null ? "Izaberi fotografiju" : "Promijeni fotografiju");
        choose.getStyleClass().add("secondary");
        choose.setGraphic(Icons.of("camera", 16));
        choose.setOnAction(e -> choose());
        info.getStyleClass().add("muted");
        preview.setMinSize(SIZE, SIZE);
        preview.getChildren().setAll(existingPhoto == null
                ? Icons.of("user", 40) : Avatars.of(existingPhoto, fullName, SIZE));
        setAlignment(Pos.CENTER_LEFT);
        getChildren().addAll(preview, new VBox(5, choose, info));
    }

    private void choose() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Izaberite fotografiju");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Slike", "*.jpg", "*.jpeg", "*.png", "*.JPG", "*.JPEG", "*.PNG"));
        File file = chooser.showOpenDialog(getScene().getWindow());
        if (file != null) {
            setPhoto(file.toPath());
        }
    }

    /** Prihvata samo fajl koji se zaista može otvoriti kao slika. */
    void setPhoto(Path file) {
        if (new Image(file.toUri().toString(), SIZE, SIZE, true, true).isError()) {
            info.setText("Fajl nije ispravna slika.");
            return;
        }
        chosen = file;
        preview.getChildren().setAll(Avatars.ofFile(file, fullName, SIZE));
        info.setText(file.getFileName().toString());
    }

    /** Poruka o grešci ako fotografija nije dodana, inače null. */
    public String error() {
        return chosen == null && existingPhoto == null ? "Fotografija je obavezna. Izaberite sliku." : null;
    }

    /**
     * Sprema novu sliku i predaje ime fajla upisu u bazu. Ako upis ne uspije, nova slika se briše;
     * ako uspije, briše se stara koju je nova zamijenila.
     */
    public void save(Consumer<String> databaseWrite) {
        if (chosen == null) {
            databaseWrite.accept(existingPhoto);
            return;
        }
        String stored = service.store(chosen);
        try {
            databaseWrite.accept(stored);
        } catch (RuntimeException e) {
            service.delete(stored);
            throw e;
        }
        service.delete(existingPhoto);
    }
}

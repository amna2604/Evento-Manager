package ba.evento.manager.controller;

import ba.evento.manager.dao.PhotoDao;
import ba.evento.manager.model.Photo;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.service.PhotoService;
import ba.evento.manager.util.Dialogs;
import ba.evento.manager.util.Formats;
import ba.evento.manager.util.Theme;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Kartica "Fotografije": slike s promocije, povezane s datumom, lokacijom i koordinatorom. */
public class PhotosTabController {

    @FXML
    private TilePane tiles;
    @FXML
    private Button addButton;

    private final PhotoDao photoDao = new PhotoDao();
    private final PhotoService photoService = new PhotoService();
    private Promotion promotion;
    private boolean editable;

    void show(Promotion promotion, boolean editable) {
        this.promotion = promotion;
        this.editable = editable;
        addButton.setVisible(editable);
        addButton.setManaged(editable);
        refresh();
    }

    private void refresh() {
        tiles.getChildren().clear();
        List<Photo> photos = photoDao.findByPromotion(promotion.id());
        if (photos.isEmpty()) {
            Label empty = new Label("Još nema fotografija za ovu promociju.");
            empty.getStyleClass().add("muted");
            tiles.getChildren().add(empty);
            return;
        }
        for (Photo photo : photos) {
            tiles.getChildren().add(tile(photo));
        }
    }

    private VBox tile(Photo photo) {
        Path file = photoService.fileOf(photo);
        StackPane picture = new StackPane();
        picture.setPrefSize(230, 150);
        picture.setMaxSize(230, 150);
        if (Files.exists(file)) {
            ImageView view = new ImageView(new Image(file.toUri().toString(), 260, 170, false, true, true));
            view.setFitWidth(230);
            view.setFitHeight(150);
            Rectangle clip = new Rectangle(230, 150);
            clip.setArcWidth(14);
            clip.setArcHeight(14);
            view.setClip(clip);
            picture.getChildren().add(view);
            picture.setOnMouseClicked(e -> showLarge(file, photo));
        } else {
            picture.getChildren().add(new Label("Fajl nije pronađen"));
        }

        String meta = Formats.date(photo.promotionDate()) + " · " + photo.cityName();
        Label metaLabel = new Label(meta);
        metaLabel.getStyleClass().add("photo-meta");
        Label coordinator = new Label(photo.coordinatorName() == null ? "Koordinator: -" : "Koordinator: " + photo.coordinatorName());
        coordinator.getStyleClass().add("muted");
        VBox box = new VBox(5, picture, metaLabel, coordinator);
        if (photo.caption() != null && !photo.caption().isBlank()) {
            Label caption = new Label(photo.caption());
            caption.setWrapText(true);
            caption.setMaxWidth(230);
            box.getChildren().add(caption);
        }
        if (editable) {
            Button delete = new Button("Ukloni");
            delete.getStyleClass().add("link-button");
            delete.setOnAction(e -> {
                if (Dialogs.confirm(tiles.getScene().getWindow(), "Uklanjanje", "Ukloniti ovu fotografiju?")) {
                    Dialogs.run(tiles.getScene().getWindow(), () -> {
                        photoService.delete(photo);
                        refresh();
                    });
                }
            });
            box.getChildren().add(delete);
        }
        box.getStyleClass().add("photo-tile");
        return box;
    }

    private void showLarge(Path file, Photo photo) {
        ImageView view = new ImageView(new Image(file.toUri().toString(), 1000, 700, true, true));
        StackPane root = new StackPane(view);
        root.getStyleClass().add("photo-viewer");
        Theme.apply(root);
        Stage stage = new Stage();
        stage.initOwner(tiles.getScene().getWindow());
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(photo.promotionTitle());
        stage.setScene(new Scene(root));
        stage.show();
    }

    @FXML
    private void onAdd() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Izaberite fotografije");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Slike", "*.jpg", "*.jpeg", "*.png"));
        List<File> files = chooser.showOpenMultipleDialog(tiles.getScene().getWindow());
        if (files == null || files.isEmpty()) {
            return;
        }
        Dialogs.run(tiles.getScene().getWindow(), () -> {
            try {
                for (File file : files) {
                    photoService.add(promotion.id(), file.toPath(), null);
                }
            } catch (IOException e) {
                throw new IllegalArgumentException("Fotografiju nije moguće kopirati: " + e.getMessage());
            }
            refresh();
        });
    }
}

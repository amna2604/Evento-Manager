package ba.evento.manager.controller;

import ba.evento.manager.dao.CityDao;
import ba.evento.manager.dao.PhotoDao;
import ba.evento.manager.dao.PromotionDao;
import ba.evento.manager.model.City;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.Formats;
import ba.evento.manager.util.Icons;
import ba.evento.manager.util.ViewLoader;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PhotoArchiveController {

    @FXML
    private Button backButton;
    @FXML
    private Label pathLabel;
    @FXML
    private StackPane content;

    private final CityDao cityDao = new CityDao();
    private final PromotionDao promotionDao = new PromotionDao();
    private final PhotoDao photoDao = new PhotoDao();
    private Runnable parent;

    @FXML
    private void initialize() {
        backButton.setGraphic(Icons.of("back", 16));
        showCities();
    }

    @FXML
    private void onBack() {
        parent.run();
    }

    private void showCities() {
        navigate("Fotografije po gradovima", null);
        Map<Long, Integer> counts = photoDao.countByPromotion();
        List<Promotion> promotions = promotionDao.findAll(null);
        List<Node> folders = new ArrayList<>();
        for (City city : cityDao.findAll()) {
            List<Promotion> inCity = promotions.stream().filter(p -> p.cityId() == city.id()).toList();
            int photos = inCity.stream().mapToInt(p -> counts.getOrDefault(p.id(), 0)).sum();
            folders.add(folder(city.name(), "Promocija: " + inCity.size(), photos, () -> showPromotions(city)));
        }
        showFolders(folders, "Još nema unesenih gradova.");
    }

    private void showPromotions(City city) {
        navigate(city.name(), this::showCities);
        Map<Long, Integer> counts = photoDao.countByPromotion();
        // PromotionDao vraća najnovije promocije prve
        List<Node> folders = new ArrayList<>();
        for (Promotion p : promotionDao.findAll(city.id())) {
            folders.add(folder(Formats.date(p.date()), p.title(), counts.getOrDefault(p.id(), 0),
                    () -> showPhotos(city, p)));
        }
        showFolders(folders, "U gradu " + city.name() + " još nema promocija.");
    }

    private void showPhotos(City city, Promotion promotion) {
        navigate(city.name() + "  ›  " + Formats.date(promotion.date()) + "  ›  " + promotion.title(),
                () -> showPromotions(city));
        // isti prikaz kao na kartici "Fotografije" u detaljima promocije
        ViewLoader.Loaded<PhotosTabController> photos = ViewLoader.load("PhotosTab");
        photos.controller().show(promotion, Session.canEdit(promotion));
        content.getChildren().setAll(photos.root());
    }

    private void navigate(String path, Runnable parent) {
        this.parent = parent;
        pathLabel.setText(path);
        backButton.setVisible(parent != null);
        backButton.setManaged(parent != null);
    }

    private void showFolders(List<Node> folders, String emptyText) {
        if (folders.isEmpty()) {
            Label empty = new Label(emptyText);
            empty.getStyleClass().add("muted");
            content.getChildren().setAll(empty);
            return;
        }
        FlowPane pane = new FlowPane(14, 14);
        pane.getChildren().setAll(folders);
        pane.getStyleClass().add("photo-grid");
        ScrollPane scroll = new ScrollPane(pane);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        content.getChildren().setAll(scroll);
    }

    private static Button folder(String title, String subtitle, int photos, Runnable open) {
        Label name = new Label(title);
        name.getStyleClass().add("row-title");
        Label detail = new Label(subtitle);
        detail.getStyleClass().add("muted");
        Label count = new Label("Fotografija: " + photos);
        count.getStyleClass().add("muted");
        VBox box = new VBox(4, Icons.of("folder", 40), name, detail, count);
        box.setAlignment(Pos.CENTER_LEFT);
        Button button = new Button();
        button.setGraphic(box);
        button.getStyleClass().add("folder-tile");
        button.setPrefWidth(200);
        button.setAccessibleText(title + ", " + subtitle);
        button.setOnAction(e -> open.run());
        return button;
    }
}

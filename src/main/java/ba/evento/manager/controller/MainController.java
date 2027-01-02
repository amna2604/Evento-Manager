package ba.evento.manager.controller;

import ba.evento.manager.Main;
import ba.evento.manager.model.Notification;
import ba.evento.manager.model.User;
import ba.evento.manager.service.NotificationService;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.Avatars;
import ba.evento.manager.util.Branding;
import ba.evento.manager.util.Dialogs;
import ba.evento.manager.util.Icons;
import ba.evento.manager.util.Theme;
import ba.evento.manager.util.ViewLoader;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.Window;
import javafx.util.Duration;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MainController {

    @FXML
    private BorderPane root;
    @FXML
    private StackPane content;
    @FXML
    private HBox brandBox;
    @FXML
    private Label pageTitle;
    @FXML
    private Label userName;
    @FXML
    private Label userRole;
    @FXML
    private StackPane avatarBox;
    @FXML
    private Label badge;
    @FXML
    private Button notificationButton;
    @FXML
    private ToggleButton themeToggle;
    @FXML
    private Button logoutButton;
    @FXML
    private ToggleGroup navGroup;
    @FXML
    private ToggleButton navHome;
    @FXML
    private ToggleButton navPromotions;
    @FXML
    private ToggleButton navPromoters;
    @FXML
    private ToggleButton navStock;
    @FXML
    private ToggleButton navReports;
    @FXML
    private ToggleButton navDatabase;
    @FXML
    private ToggleButton navSettings;

    private final NotificationService notificationService = new NotificationService();
    private final Map<Toggle, Navigator.View> views = new LinkedHashMap<>();
    private Navigator.View current;
    private NotificationPanel notificationPanel;
    private Circle themeThumb;

    @FXML
    private void initialize() {
        Navigator.register(this);

        views.put(navHome, Navigator.View.HOME);
        views.put(navPromotions, Navigator.View.PROMOTIONS);
        views.put(navPromoters, Navigator.View.PROMOTERS);
        views.put(navStock, Navigator.View.STOCK);
        views.put(navReports, Navigator.View.REPORTS);
        views.put(navDatabase, Navigator.View.DATABASE);
        views.put(navSettings, Navigator.View.SETTINGS);

        navHome.setGraphic(Icons.of("home", 19));
        navPromotions.setGraphic(Icons.of("calendar", 19));
        navPromoters.setGraphic(Icons.of("people", 19));
        navStock.setGraphic(Icons.of("box", 19));
        navReports.setGraphic(Icons.of("chart", 19));
        navDatabase.setGraphic(Icons.of("database", 19));
        navSettings.setGraphic(Icons.of("sliders", 19));
        logoutButton.setGraphic(Icons.of("logout", 17));
        notificationButton.setGraphic(Icons.of("bell", 20));
        navDatabase.setVisible(Session.isManager());
        navDatabase.setManaged(Session.isManager());
        buildThemeToggle();
        notificationPanel = new NotificationPanel(notificationButton, () -> show(Navigator.View.PROMOTIONS));
        root.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            if (!notificationButton.contains(notificationButton.sceneToLocal(e.getSceneX(), e.getSceneY()))) {
                notificationPanel.hide();
            }
        });

        showBrand();

        showUser();

        navGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null) {
                // klik na vec izabranu stavku ne smije ostaviti navigaciju bez izbora
                old.setSelected(true);
            } else {
                load(views.get(now));
            }
        });
        navHome.setSelected(true);
        refreshNotifications();
    }

    void showUser() {
        User user = Session.user();
        userName.setText(user.fullName());
        userRole.setText(user.role().label() + (user.cityName() != null ? " · " + user.cityName() : ""));
        avatarBox.getChildren().setAll(Avatars.of(user.photo(), user.fullName(), 38));
    }

    @FXML
    private void onAccount() {
        show(Navigator.View.SETTINGS);
    }

    void show(Navigator.View view) {
        Toggle toggle = views.entrySet().stream()
                .filter(e -> e.getValue() == view).map(Map.Entry::getKey).findFirst().orElseThrow();
        if (toggle.isSelected()) {
            load(view);
        } else {
            toggle.setSelected(true);
        }
    }

    private void load(Navigator.View view) {
        current = view;
        pageTitle.setText(view.title());
        if (MainController.class.getResource("/view/" + view.fxml() + ".fxml") == null) {
            Label soon = new Label("Ekran \"" + view.title() + "\" je u izradi.");
            soon.getStyleClass().add("muted");
            content.getChildren().setAll(soon);
            return;
        }
        Dialogs.run(window(), () -> {
            ViewLoader.Loaded<?> loaded = ViewLoader.load(view.fxml());
            content.getChildren().setAll(loaded.root());
        });
        refreshNotifications();
    }

    void reloadCurrent() {
        show(current);
    }

    Window window() {
        return Main.stage();
    }

    @FXML
    private void onNotifications() {
        notificationPanel.toggle(loadNotifications());
    }

    private void refreshNotifications() {
        int count = loadNotifications().size();
        badge.setText(String.valueOf(count));
        badge.setVisible(count > 0);
        badge.setManaged(count > 0);
    }

    private List<Notification> loadNotifications() {
        try {
            return notificationService.forUser(Session.user());
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    @FXML
    private void onToggleTheme() {
        Theme.setDark(!Theme.isDark());
        Theme.apply(root);
        updateThemeToggle(true);
    }

    @FXML
    private void onLogout() {
        Main.showLogin();
    }

    /** Prekidač: sunce lijevo, mjesec desno, a kružić stoji na temi koja je uključena. */
    private void buildThemeToggle() {
        themeThumb = new Circle(12);
        themeThumb.getStyleClass().add("theme-thumb");
        StackPane sun = Icons.of("sun", 15);
        StackPane moon = Icons.of("moon", 14);
        sun.getStyleClass().add("theme-sun");
        moon.getStyleClass().add("theme-moon");
        StackPane track = new StackPane(themeThumb, sun, moon);
        track.getStyleClass().add("theme-track");
        track.setMinSize(60, 30);
        track.setMaxSize(60, 30);
        StackPane.setAlignment(themeThumb, Pos.CENTER_LEFT);
        StackPane.setMargin(themeThumb, new Insets(0, 0, 0, 3));
        StackPane.setAlignment(sun, Pos.CENTER_LEFT);
        StackPane.setMargin(sun, new Insets(0, 0, 0, 7.5));
        StackPane.setAlignment(moon, Pos.CENTER_RIGHT);
        StackPane.setMargin(moon, new Insets(0, 8, 0, 0));
        themeToggle.setGraphic(track);
        updateThemeToggle(false);
    }

    private void updateThemeToggle(boolean animate) {
        boolean dark = Theme.isDark();
        String action = dark ? "Uključi svijetlu temu" : "Uključi tamnu temu";
        themeToggle.setSelected(dark);
        themeToggle.setTooltip(new Tooltip(action));
        themeToggle.setAccessibleText(action);
        double position = dark ? 30 : 0;
        if (animate) {
            TranslateTransition move = new TranslateTransition(Duration.millis(160), themeThumb);
            move.setToX(position);
            move.play();
        } else {
            themeThumb.setTranslateX(position);
        }
    }

    private void showBrand() {
        var logo = Branding.logo(176);
        if (logo != null) {
            brandBox.getChildren().add(logo);
            return;
        }
        Label star = new Label();
        star.setGraphic(Icons.of("star", 26));
        star.getStyleClass().add("brand-mark");
        Label name1 = new Label("EVENTO");
        name1.getStyleClass().add("brand-name");
        Label name2 = new Label("MANAGER");
        name2.getStyleClass().add("brand-name-light");
        brandBox.getChildren().addAll(star, new VBox(-2, name1, name2));
    }
}

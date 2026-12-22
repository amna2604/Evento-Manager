package ba.evento.manager.controller;

import ba.evento.manager.dao.PromotionDao;
import ba.evento.manager.dao.StatsDao;
import ba.evento.manager.model.DashboardStats;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.model.PromotionStatus;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.Branding;
import ba.evento.manager.util.Chips;
import ba.evento.manager.util.Dialogs;
import ba.evento.manager.util.Formats;
import ba.evento.manager.util.Icons;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;

public class DashboardController {

    @FXML
    private StackPane hero;
    @FXML
    private StackPane upcomingIcon;
    @FXML
    private StackPane quickIcon;
    @FXML
    private VBox upcomingBox;
    @FXML
    private TilePane quickPane;
    @FXML
    private StackPane promotionsIcon;
    @FXML
    private StackPane promotersIcon;
    @FXML
    private StackPane freeIcon;
    @FXML
    private StackPane planIcon;
    @FXML
    private Label promotionsValue;
    @FXML
    private Label promotersValue;
    @FXML
    private Label freeValue;
    @FXML
    private Label planValue;

    private final StatsDao statsDao = new StatsDao();
    private final PromotionDao promotionDao = new PromotionDao();

    @FXML
    private void initialize() {
        promotionsIcon.getChildren().add(Icons.of("calendar", 26));
        promotersIcon.getChildren().add(Icons.of("people", 26));
        freeIcon.getChildren().add(Icons.of("gift", 26));
        planIcon.getChildren().add(Icons.of("chart", 26));

        upcomingIcon.getChildren().add(Icons.of("calendar", 22));
        quickIcon.getChildren().add(Icons.of("bolt", 20));
        buildHero();

        YearMonth month = YearMonth.now();
        Long scope = Session.cityScope();
        DashboardStats stats = statsDao.dashboard(scope, month.atDay(1), month.atEndOfMonth());
        promotionsValue.setText(String.valueOf(stats.promotionsThisMonth()));
        promotersValue.setText(String.valueOf(stats.activePromoters()));
        freeValue.setText(String.format("%,d", stats.freeGiven()).replace(',', '.'));
        planValue.setText(stats.planCompletionPercent() + "%");

        showUpcoming(promotionDao.findAll(scope));
        buildQuickActions();
    }

    private void buildHero() {
        String firstName = Session.user().fullName().split(" ")[0];
        Label title = new Label("Dobro došli u Evento!");
        title.getStyleClass().add("hero-title");
        Label subtitle = new Label("Vaš partner u promocijama i događajima.");
        subtitle.getStyleClass().add("hero-subtitle");
        Label period = new Label(firstName + " · pregled za " + Formats.month(YearMonth.now())
                + (Session.isManager() ? "" : " · " + Session.user().cityName()));
        period.getStyleClass().add("hero-period");
        Button open = new Button("Pregledaj događaje");
        open.getStyleClass().add("primary");
        open.setGraphic(Icons.of("arrow", 18));
        open.setOnAction(e -> Navigator.go(Navigator.View.PROMOTIONS));
        VBox left = new VBox(8, title, subtitle, period, open);
        left.setAlignment(Pos.CENTER_LEFT);
        left.setPadding(new Insets(0, 0, 0, 40));

        Circle ring = new Circle(150);
        ring.setFill(Color.TRANSPARENT);
        ring.setStroke(Color.web("#8b5cff"));
        ring.setStrokeWidth(3);
        ring.setEffect(new DropShadow(28, Color.web("#7c4dff")));
        Circle inner = new Circle(136);
        inner.setFill(Color.web("#000000", 0.8));
        inner.setStroke(Color.web("#5b34c9", 0.5));
        inner.setStrokeWidth(1);
        StackPane badge = new StackPane(ring, inner);
        badge.setMouseTransparent(true);
        badge.setMaxWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        badge.setMaxHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        var logo = Branding.logo(180);
        if (logo != null) {
            badge.getChildren().add(logo);
        }
        StackPane.setAlignment(left, Pos.CENTER_LEFT);
        StackPane.setAlignment(badge, Pos.CENTER_RIGHT);
        StackPane.setMargin(badge, new Insets(0, 30, 0, 0));
        hero.getChildren().addAll(left, badge);
        Rectangle clip = new Rectangle();
        clip.setArcWidth(30);
        clip.setArcHeight(30);
        clip.widthProperty().bind(hero.widthProperty());
        clip.heightProperty().bind(hero.heightProperty());
        hero.setClip(clip);
    }

    private void showUpcoming(List<Promotion> all) {
        LocalDate today = LocalDate.now();
        List<Promotion> upcoming = all.stream()
                .filter(p -> !p.date().isBefore(today) && p.status() != PromotionStatus.OTKAZANA
                        && p.status() != PromotionStatus.ZAVRSENA)
                .sorted(Comparator.comparing(Promotion::date))
                .limit(5).toList();
        boolean fallback = upcoming.isEmpty();
        if (fallback) {
            upcoming = all.stream().limit(5).toList();
        }
        upcomingBox.getChildren().clear();
        if (upcoming.isEmpty()) {
            upcomingBox.getChildren().add(emptyText("Još nema promocija."));
            return;
        }
        if (fallback) {
            upcomingBox.getChildren().add(emptyText("Nema predstojećih promocija, prikazane su posljednje."));
        }
        for (Promotion p : upcoming) {
            upcomingBox.getChildren().add(upcomingRow(p));
        }
    }

    private HBox upcomingRow(Promotion p) {
        StackPane thumb = new StackPane(Icons.of("calendar", 26));
        thumb.getStyleClass().add("promo-thumb");
        thumb.setMinSize(64, 52);
        thumb.setPrefSize(64, 52);

        Label title = new Label(p.title());
        title.getStyleClass().add("row-title");
        HBox cityMeta = new HBox(5, Icons.of("pin", 15), new Label(p.cityName()));
        HBox dateMeta = new HBox(5, Icons.of("calendar", 15), new Label(Formats.date(p.date())));
        cityMeta.setAlignment(Pos.CENTER_LEFT);
        dateMeta.setAlignment(Pos.CENTER_LEFT);
        HBox meta = new HBox(18, cityMeta, dateMeta);
        meta.getStyleClass().add("promo-meta");
        VBox text = new VBox(4, title, meta);
        HBox.setHgrow(text, Priority.ALWAYS);

        Label chevron = new Label();
        chevron.setGraphic(Icons.of("chevron", 18));
        chevron.getStyleClass().add("chevron");

        HBox row = new HBox(14, thumb, text, Chips.status(p.status()), chevron);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("recent-row");
        row.setOnMouseClicked(e -> Navigator.openPromotion(p.id()));
        return row;
    }

    private void buildQuickActions() {
        quickPane.getChildren().clear();
        if (Session.isManager()) {
            quickPane.getChildren().add(quickButton("Nova promocija", "plus", this::onNewPromotion));
            quickPane.getChildren().add(quickButton("Dodaj korisnika", "user", () -> Navigator.go(Navigator.View.SETTINGS)));
        } else {
            quickPane.getChildren().add(quickButton("Moje promocije", "calendar", () -> Navigator.go(Navigator.View.PROMOTIONS)));
            quickPane.getChildren().add(quickButton("Promoteri", "people", () -> Navigator.go(Navigator.View.PROMOTERS)));
        }
        quickPane.getChildren().add(quickButton("Izvještaji", "chart", () -> Navigator.go(Navigator.View.REPORTS)));
        quickPane.getChildren().add(quickButton("Zalihe i oprema", "box", () -> Navigator.go(Navigator.View.STOCK)));
    }

    private static Button quickButton(String text, String icon, Runnable action) {
        Button button = new Button(text);
        button.setGraphic(Icons.of(icon, 18));
        button.setGraphicTextGap(6);
        button.getStyleClass().add("quick-action");
        button.setPrefWidth(154);
        button.setOnAction(e -> action.run());
        return button;
    }

    private void onNewPromotion() {
        var owner = hero.getScene().getWindow();
        PromotionForm.show(owner, null).ifPresent(promotion -> Dialogs.run(owner, () -> {
            long id = promotionDao.insert(promotion, Session.user().id());
            Navigator.openPromotion(id);
        }));
    }

    private static Label emptyText(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("muted");
        label.setWrapText(true);
        return label;
    }

    @FXML
    private void onShowAllPromotions() {
        Navigator.go(Navigator.View.PROMOTIONS);
    }

}

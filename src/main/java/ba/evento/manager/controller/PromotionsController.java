package ba.evento.manager.controller;

import ba.evento.manager.dao.CityDao;
import ba.evento.manager.dao.PromotionDao;
import ba.evento.manager.model.City;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.model.PromotionStatus;
import ba.evento.manager.model.ReportStatus;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.Chips;
import ba.evento.manager.util.Dialogs;
import ba.evento.manager.util.Formats;
import ba.evento.manager.util.Icons;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PromotionsController {

    private static final City ALL_CITIES = new City(0, "Svi gradovi");

    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<Object> statusFilter;
    @FXML
    private ComboBox<City> cityFilter;
    @FXML
    private Button newButton;
    @FXML
    private Button deleteButton;
    @FXML
    private Label countLabel;
    @FXML
    private TableView<Promotion> table;
    @FXML
    private TableColumn<Promotion, String> dateColumn;
    @FXML
    private TableColumn<Promotion, String> titleColumn;
    @FXML
    private TableColumn<Promotion, String> cityColumn;
    @FXML
    private TableColumn<Promotion, String> locationColumn;
    @FXML
    private TableColumn<Promotion, String> coordinatorColumn;
    @FXML
    private TableColumn<Promotion, PromotionStatus> statusColumn;
    @FXML
    private TableColumn<Promotion, ReportStatus> reportColumn;

    private final PromotionDao promotionDao = new PromotionDao();
    private final ObservableList<Promotion> items = FXCollections.observableArrayList();
    private FilteredList<Promotion> filtered;

    @FXML
    private void initialize() {
        dateColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(Formats.date(c.getValue().date())));
        titleColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().title()));
        cityColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().cityName()));
        locationColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(orDash(c.getValue().location())));
        coordinatorColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(orDash(c.getValue().coordinatorName())));
        statusColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().status()));
        statusColumn.setCellFactory(col -> Chips.statusCell());
        reportColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().reportStatus()));
        reportColumn.setCellFactory(col -> Chips.reportCell());
        // datum je tekst "dd.MM.yyyy.", pa se sortira po stvarnom datumu
        dateColumn.setComparator((a, b) -> toSortKey(a).compareTo(toSortKey(b)));

        newButton.setGraphic(Icons.of("plus", 16));
        newButton.setVisible(Session.isManager());
        newButton.setManaged(Session.isManager());
        deleteButton.setVisible(Session.isManager());
        deleteButton.setManaged(Session.isManager());

        statusFilter.getItems().add("Svi statusi");
        statusFilter.getItems().addAll((Object[]) PromotionStatus.values());
        statusFilter.getSelectionModel().selectFirst();

        if (Session.isManager()) {
            cityFilter.getItems().add(ALL_CITIES);
            cityFilter.getItems().addAll(new CityDao().findAll());
            cityFilter.getSelectionModel().selectFirst();
        } else {
            cityFilter.setVisible(false);
            cityFilter.setManaged(false);
        }

        filtered = new FilteredList<>(items, p -> true);
        SortedList<Promotion> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.setPlaceholder(new Label("Nema promocija za zadate uslove."));
        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                onOpen();
            }
        });

        searchField.textProperty().addListener((obs, old, now) -> applyFilter());
        statusFilter.valueProperty().addListener((obs, old, now) -> applyFilter());
        cityFilter.valueProperty().addListener((obs, old, now) -> applyFilter());

        reload();
    }

    private void reload() {
        Dialogs.run(null, () -> items.setAll(promotionDao.findAll(Session.cityScope())));
        applyFilter();
    }

    private void applyFilter() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        Object status = statusFilter.getValue();
        City city = cityFilter.getValue();
        filtered.setPredicate(p -> {
            if (status instanceof PromotionStatus s && p.status() != s) {
                return false;
            }
            if (city != null && city.id() != 0 && p.cityId() != city.id()) {
                return false;
            }
            if (query.isEmpty()) {
                return true;
            }
            List<String> haystack = new ArrayList<>(List.of(p.title(), p.clientName(), p.cityName()));
            haystack.add(orDash(p.location()));
            haystack.add(orDash(p.coordinatorName()));
            return haystack.stream().anyMatch(s -> s.toLowerCase(Locale.ROOT).contains(query));
        });
        countLabel.setText("Prikazano: " + filtered.size() + " od " + items.size());
    }

    @FXML
    private void onNew() {
        PromotionForm.show(table.getScene().getWindow(), null).ifPresent(promotion -> {
            Dialogs.run(table.getScene().getWindow(), () -> {
                long id = promotionDao.insert(promotion, Session.user().id());
                reload();
                Navigator.openPromotion(id);
            });
        });
    }

    @FXML
    private void onOpen() {
        Promotion selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            Navigator.openPromotion(selected.id());
        }
    }

    @FXML
    private void onDelete() {
        Promotion selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(table.getScene().getWindow(), "Brisanje", "Prvo izaberite promociju u tabeli.");
            return;
        }
        boolean ok = Dialogs.confirm(table.getScene().getWindow(), "Brisanje promocije",
                "Obrisati promociju \"" + selected.title() + "\"?\n"
                        + "Biće obrisani i unosi prodaje, dnevnice, fotografije i izvještaj za nju.");
        if (ok) {
            Dialogs.run(table.getScene().getWindow(), () -> {
                promotionDao.delete(selected.id());
                reload();
            });
        }
    }

    private static String orDash(String text) {
        return text == null || text.isBlank() ? "-" : text;
    }

    /** Pretvara "dd.MM.yyyy." u "yyyyMMdd" da se tekst moze porediti kao datum. */
    private static String toSortKey(String formatted) {
        String[] p = formatted.split("\\.");
        return p.length >= 3 ? p[2] + p[1] + p[0] : formatted;
    }
}

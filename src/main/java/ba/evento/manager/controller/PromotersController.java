package ba.evento.manager.controller;

import ba.evento.manager.dao.CityDao;
import ba.evento.manager.dao.PromoterDao;
import ba.evento.manager.model.City;
import ba.evento.manager.model.Promoter;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.Avatars;
import ba.evento.manager.util.Dialogs;
import ba.evento.manager.util.Formats;
import ba.evento.manager.util.FormDialog;
import ba.evento.manager.util.Icons;
import ba.evento.manager.util.PhotoPicker;
import ba.evento.manager.util.Validators;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.YearMonth;
import java.util.Locale;

public class PromotersController {

    @FXML
    private TextField searchField;
    @FXML
    private Label monthLabel;
    @FXML
    private Button newButton;
    @FXML
    private TableView<Promoter> table;
    @FXML
    private TableColumn<Promoter, String> nameColumn;
    @FXML
    private TableColumn<Promoter, String> phoneColumn;
    @FXML
    private TableColumn<Promoter, String> cityColumn;
    @FXML
    private TableColumn<Promoter, Integer> countColumn;
    @FXML
    private TableColumn<Promoter, String> allowanceColumn;
    @FXML
    private TableColumn<Promoter, String> activeColumn;

    private final PromoterDao dao = new PromoterDao();
    private final ObservableList<Promoter> items = FXCollections.observableArrayList();
    private FilteredList<Promoter> filtered;
    private final YearMonth month = YearMonth.now();

    @FXML
    private void initialize() {
        nameColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().fullName()));
        nameColumn.setCellFactory(c -> Avatars.nameCell(Promoter::photo));
        phoneColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().phone() == null ? "-" : c.getValue().phone()));
        cityColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().cityName()));
        countColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().promotionsThisMonth()));
        allowanceColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(Formats.money(c.getValue().allowanceThisMonth())));
        activeColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().active() ? "Aktivan" : "Neaktivan"));
        countColumn.getStyleClass().add("numeric");
        allowanceColumn.getStyleClass().add("numeric");
        monthLabel.setText("Podaci za " + Formats.month(month) + " (dnevnice samo za završene promocije)");
        newButton.setGraphic(Icons.of("plus", 16));

        filtered = new FilteredList<>(items, p -> true);
        SortedList<Promoter> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.setPlaceholder(new Label("Nema promotera."));
        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                onEdit();
            }
        });
        searchField.textProperty().addListener((obs, old, now) -> {
            String q = now == null ? "" : now.trim().toLowerCase(Locale.ROOT);
            filtered.setPredicate(p -> q.isEmpty() || p.fullName().toLowerCase(Locale.ROOT).contains(q)
                    || p.cityName().toLowerCase(Locale.ROOT).contains(q));
        });
        reload();
    }

    private void reload() {
        Dialogs.run(null, () -> items.setAll(dao.findAll(Session.cityScope(), month.atDay(1), month.atEndOfMonth())));
    }

    @FXML
    private void onNew() {
        edit(null);
    }

    @FXML
    private void onEdit() {
        Promoter selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(table.getScene().getWindow(), "Izmjena", "Izaberite promotora u tabeli.");
            return;
        }
        edit(selected);
    }

    private void edit(Promoter existing) {
        FormDialog form = new FormDialog(existing == null ? "Novi promotor" : "Izmjena promotora",
                table.getScene().getWindow());
        PhotoPicker photo = form.add("Fotografija *", new PhotoPicker(
                existing == null ? null : existing.photo(), existing == null ? null : existing.fullName()));
        TextField name = form.add("Ime i prezime", new TextField(existing == null ? "" : existing.fullName()));
        TextField phone = form.add("Telefon", new TextField(existing == null || existing.phone() == null ? "" : existing.phone()));
        ComboBox<City> city = form.add("Grad", new ComboBox<>());
        city.setMaxWidth(Double.MAX_VALUE);
        city.getItems().setAll(new CityDao().findAll());
        Long fixedCity = Session.cityScope();
        long preselect = existing != null ? existing.cityId() : fixedCity != null ? fixedCity : -1;
        city.getItems().stream().filter(c -> c.id() == preselect).findFirst().ifPresent(city::setValue);
        // koordinator radi samo sa promoterima iz svog grada
        city.setDisable(fixedCity != null);
        CheckBox active = form.add("Status", new CheckBox("Aktivan"));
        active.setSelected(existing == null || existing.active());

        boolean ok = form.showAndConfirm("Spremi", () -> {
            String nameError = Validators.personNameError(name.getText());
            if (nameError != null) {
                return nameError;
            }
            if (!Validators.isValidPhone(phone.getText())) {
                return "Telefon nije u ispravnom formatu.";
            }
            return city.getValue() == null ? "Izaberite grad." : photo.error();
        });
        if (ok) {
            String phoneText = Validators.isBlank(phone.getText()) ? null : phone.getText().trim();
            Dialogs.run(table.getScene().getWindow(), () -> {
                String fullName = Validators.normalize(name.getText());
                photo.save(fileName -> {
                    if (existing == null) {
                        dao.insert(fullName, phoneText, city.getValue().id(), fileName);
                    } else {
                        dao.update(existing.id(), fullName, phoneText, city.getValue().id(), active.isSelected(), fileName);
                    }
                });
                reload();
            });
        }
    }
}

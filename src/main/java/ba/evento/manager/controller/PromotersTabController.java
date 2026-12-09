package ba.evento.manager.controller;

import ba.evento.manager.dao.PromoterDao;
import ba.evento.manager.dao.PromotionDao;
import ba.evento.manager.dao.PromotionPromoterDao;
import ba.evento.manager.model.Promoter;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.model.PromotionPromoter;
import ba.evento.manager.service.AllowanceCalculator;
import ba.evento.manager.util.Dialogs;
import ba.evento.manager.util.Formats;
import ba.evento.manager.util.FormDialog;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/** Kartica "Promoteri i dnevnice": ko je radio na promociji i koliko mu pripada. */
public class PromotersTabController {

    @FXML
    private TableView<PromotionPromoter> table;
    @FXML
    private TableColumn<PromotionPromoter, String> nameColumn;
    @FXML
    private TableColumn<PromotionPromoter, String> phoneColumn;
    @FXML
    private TableColumn<PromotionPromoter, String> allowanceColumn;
    @FXML
    private Button addButton;
    @FXML
    private Button removeButton;
    @FXML
    private Label totalLabel;

    private final PromotionPromoterDao dao = new PromotionPromoterDao();
    private final PromoterDao promoterDao = new PromoterDao();
    private final ObservableList<PromotionPromoter> items = FXCollections.observableArrayList();
    private Promotion promotion;
    private Runnable onChanged;

    @FXML
    private void initialize() {
        nameColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().promoterName()));
        phoneColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().phone() == null ? "-" : c.getValue().phone()));
        allowanceColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(Formats.money(c.getValue().allowance())));
        table.setItems(items);
        table.setPlaceholder(new Label("Nijedan promotor nije dodijeljen ovoj promociji."));
    }

    void show(Promotion promotion, boolean editable) {
        this.promotion = promotion;
        items.setAll(dao.findByPromotion(promotion.id()));
        for (Button b : List.of(addButton, removeButton)) {
            b.setVisible(editable);
            b.setManaged(editable);
        }
        updateTotal();
    }

    /** Nakon dodavanja ili uklanjanja ponovo se cita promocija da brojac promotera bude tacan. */
    private void refreshAfterChange() {
        Promotion fresh = new PromotionDao().findById(promotion.id()).orElse(promotion);
        show(fresh, true);
        if (onChanged != null) {
            onChanged.run();
        }
    }

    void setOnChanged(Runnable onChanged) {
        this.onChanged = onChanged;
    }

    private void updateTotal() {
        BigDecimal total = AllowanceCalculator.total(items.stream().map(PromotionPromoter::allowance).toList());
        totalLabel.setText("Promotera: " + items.size() + " od " + promotion.requiredPromoters()
                + " potrebnih   |   Ukupno dnevnica: " + Formats.money(total));
    }

    @FXML
    private void onAdd() {
        if (!promotion.needsMorePromoters()) {
            Dialogs.info(table.getScene().getWindow(), "Promoteri",
                    "Već je dodijeljen potreban broj promotera (" + promotion.requiredPromoters() + "). "
                            + "Ako treba više, obratite se menadžeru.");
            return;
        }
        List<Long> assigned = items.stream().map(PromotionPromoter::promoterId).toList();
        // promoteri iz grada promocije idu prvi u listi
        List<Promoter> available = promoterDao.findActive().stream()
                .filter(p -> !assigned.contains(p.id()))
                .sorted(Comparator.comparing((Promoter p) -> p.cityId() != promotion.cityId())
                        .thenComparing(Promoter::fullName))
                .toList();
        if (available.isEmpty()) {
            Dialogs.info(table.getScene().getWindow(), "Promoteri", "Nema slobodnih aktivnih promotera.");
            return;
        }
        FormDialog form = new FormDialog("Dodaj promotora", table.getScene().getWindow());
        ComboBox<Promoter> promoter = form.add("Promotor", new ComboBox<>());
        promoter.getItems().setAll(available);
        promoter.setMaxWidth(Double.MAX_VALUE);
        form.addNote("Dnevnica za ovu promociju iznosi " + Formats.money(promotion.allowance())
                + " i određuje je menadžer. Promoteri iz grada " + promotion.cityName() + " su na vrhu liste.");

        boolean ok = form.showAndConfirm("Dodaj",
                () -> promoter.getValue() == null ? "Izaberite promotora." : null);
        if (ok) {
            Dialogs.run(table.getScene().getWindow(), () -> {
                dao.add(promotion.id(), promoter.getValue().id(), promotion.allowance());
                refreshAfterChange();
            });
        }
    }

    @FXML
    private void onRemove() {
        PromotionPromoter selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(table.getScene().getWindow(), "Uklanjanje", "Izaberite promotora u tabeli.");
            return;
        }
        if (Dialogs.confirm(table.getScene().getWindow(), "Uklanjanje", "Ukloniti promotora " + selected.promoterName() + " s promocije?")) {
            Dialogs.run(table.getScene().getWindow(), () -> {
                dao.remove(promotion.id(), selected.promoterId());
                refreshAfterChange();
            });
        }
    }
}

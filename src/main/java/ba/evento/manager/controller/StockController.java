package ba.evento.manager.controller;

import ba.evento.manager.dao.EquipmentDao;
import ba.evento.manager.dao.StockDao;
import ba.evento.manager.model.Equipment;
import ba.evento.manager.model.EquipmentMovement;
import ba.evento.manager.model.FieldHolding;
import ba.evento.manager.model.ProductStock;
import ba.evento.manager.model.StockChange;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.Dialogs;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.ToIntFunction;

/** Ekran "Zalihe i oprema": stanje opreme, zaduzenja po gradovima, kretanja i zalihe proizvoda. */
public class StockController {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy. HH:mm");

    @FXML
    private Node equipmentButtons;
    @FXML
    private Node productButtons;

    @FXML
    private TableView<Equipment> equipmentTable;
    @FXML
    private TableColumn<Equipment, String> eqNameColumn;
    @FXML
    private TableColumn<Equipment, String> eqCategoryColumn;
    @FXML
    private TableColumn<Equipment, Integer> eqTotalColumn;
    @FXML
    private TableColumn<Equipment, Integer> eqFieldColumn;
    @FXML
    private TableColumn<Equipment, Integer> eqWarehouseColumn;

    @FXML
    private TableView<FieldHolding> holdingTable;
    @FXML
    private TableColumn<FieldHolding, String> holdCityColumn;
    @FXML
    private TableColumn<FieldHolding, String> holdEquipmentColumn;
    @FXML
    private TableColumn<FieldHolding, Integer> holdQtyColumn;

    @FXML
    private TableView<EquipmentMovement> movementTable;
    @FXML
    private TableColumn<EquipmentMovement, String> mvDateColumn;
    @FXML
    private TableColumn<EquipmentMovement, String> mvEquipmentColumn;
    @FXML
    private TableColumn<EquipmentMovement, String> mvCityColumn;
    @FXML
    private TableColumn<EquipmentMovement, String> mvTypeColumn;
    @FXML
    private TableColumn<EquipmentMovement, Integer> mvQtyColumn;
    @FXML
    private TableColumn<EquipmentMovement, String> mvPromotionColumn;

    @FXML
    private TableView<ProductStock> productTable;
    @FXML
    private TableColumn<ProductStock, String> prNameColumn;
    @FXML
    private TableColumn<ProductStock, String> prClientColumn;
    @FXML
    private TableColumn<ProductStock, Integer> prStockColumn;

    @FXML
    private TableView<StockChange> changeTable;
    @FXML
    private TableColumn<StockChange, String> chDateColumn;
    @FXML
    private TableColumn<StockChange, Integer> chDeltaColumn;
    @FXML
    private TableColumn<StockChange, String> chReasonColumn;
    @FXML
    private TableColumn<StockChange, String> chUserColumn;

    private final EquipmentDao equipmentDao = new EquipmentDao();
    private final StockDao stockDao = new StockDao();

    @FXML
    private void initialize() {
        // dugmad za izmjenu vidi samo menadzer; koordinator samo gleda
        boolean manager = Session.user().isManager();
        equipmentButtons.setVisible(manager);
        equipmentButtons.setManaged(manager);
        productButtons.setVisible(manager);
        productButtons.setManaged(manager);

        eqNameColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().name()));
        eqCategoryColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(dash(c.getValue().category())));
        number(eqTotalColumn, Equipment::totalQty);
        number(eqFieldColumn, Equipment::fieldQty);
        number(eqWarehouseColumn, Equipment::warehouseQty);

        holdCityColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().cityName()));
        holdEquipmentColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().equipmentName()));
        number(holdQtyColumn, FieldHolding::qty);

        mvDateColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(DATE.format(c.getValue().date())));
        mvEquipmentColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().equipmentName()));
        mvCityColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().cityName()));
        mvTypeColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().type().label()));
        number(mvQtyColumn, EquipmentMovement::qty);
        mvPromotionColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(dash(c.getValue().promotionTitle())));

        prNameColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().name()));
        prClientColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(dash(c.getValue().clientName())));
        number(prStockColumn, ProductStock::stockQty);

        chDateColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(DATE_TIME.format(c.getValue().changedAt())));
        number(chDeltaColumn, StockChange::delta);
        chReasonColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(dash(c.getValue().reason())));
        chUserColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(dash(c.getValue().userName())));

        holdingTable.setPlaceholder(new Label("Trenutno nema opreme na terenu."));
        movementTable.setPlaceholder(new Label("Nema evidentiranih kretanja."));
        changeTable.setPlaceholder(new Label("Izaberite proizvod da vidite historiju zalihe."));
        productTable.getSelectionModel().selectedItemProperty().addListener((obs, old, now) -> loadChanges(now));

        reload();
    }

    private static <S> void number(TableColumn<S, Integer> column, ToIntFunction<S> getter) {
        column.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(getter.applyAsInt(c.getValue())));
        column.getStyleClass().add("numeric");
    }

    private static String dash(String text) {
        return text == null || text.isBlank() ? "-" : text;
    }

    private Window window() {
        return equipmentTable.getScene() == null ? null : equipmentTable.getScene().getWindow();
    }

    /** Ponovo ucitava sve tabele; izabrani proizvod ostaje izabran. */
    private void reload() {
        Dialogs.run(window(), () -> {
            equipmentTable.getItems().setAll(equipmentDao.findAll());
            holdingTable.getItems().setAll(equipmentDao.findFieldHoldings());
            movementTable.getItems().setAll(equipmentDao.findMovements(200));
            ProductStock selected = productTable.getSelectionModel().getSelectedItem();
            productTable.getItems().setAll(stockDao.findProducts());
            if (selected != null) {
                productTable.getItems().stream().filter(p -> p.id() == selected.id()).findFirst()
                        .ifPresent(p -> productTable.getSelectionModel().select(p));
            }
        });
    }

    private void loadChanges(ProductStock product) {
        changeTable.getItems().setAll(product == null ? List.of() : stockDao.findChanges(product.id()));
    }

    // ---------- oprema ----------

    @FXML
    private void onNewEquipment() {
        editEquipment(null);
    }

    @FXML
    private void onEditEquipment() {
        Equipment selected = equipmentTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(window(), "Izmjena", "Izaberite opremu u tabeli.");
            return;
        }
        editEquipment(selected);
    }

    /** Forma za novu opremu (existing == null) ili izmjenu postojece. */
    private void editEquipment(Equipment existing) {
        SimpleForm form = new SimpleForm(existing == null ? "Nova oprema" : "Izmjena opreme", window());
        TextField name = form.add("Naziv", new TextField(existing == null ? "" : existing.name()));
        TextField category = form.add("Kategorija", new TextField(
                existing == null || existing.category() == null ? "" : existing.category()));
        TextField total = form.add("Ukupna količina", new TextField(
                existing == null ? "0" : String.valueOf(existing.totalQty())));
        boolean ok = form.showAndConfirm("Spremi", () -> {
            if (SimpleForm.isBlank(name.getText())) {
                return "Unesite naziv opreme.";
            }
            int qty = SimpleForm.parseQty(total.getText());
            if (qty < 0) {
                return "Količina mora biti cijeli broj.";
            }
            if (existing != null && qty < existing.fieldQty()) {
                return "Ukupna količina ne može biti manja od količine na terenu (" + existing.fieldQty() + ").";
            }
            return null;
        });
        if (!ok) {
            return;
        }
        String cat = SimpleForm.isBlank(category.getText()) ? null : category.getText().trim();
        int qty = SimpleForm.parseQty(total.getText());
        Dialogs.run(window(), () -> {
            if (existing == null) {
                equipmentDao.insert(name.getText().trim(), cat, qty);
            } else {
                equipmentDao.update(existing.id(), name.getText().trim(), cat, qty);
            }
            reload();
        });
    }

    @FXML
    private void onDeleteEquipment() {
        Equipment selected = equipmentTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(window(), "Brisanje", "Izaberite opremu u tabeli.");
            return;
        }
        if (!Dialogs.confirm(window(), "Brisanje", "Obrisati \"" + selected.name() + "\"?")) {
            return;
        }
        Dialogs.run(window(), () -> {
            try {
                equipmentDao.delete(selected.id());
            } catch (RuntimeException e) {
                // baza ne da obrisati opremu koja ima kretanja (strani kljuc)
                throw new IllegalArgumentException("Opremu nije moguće obrisati jer postoji evidencija njenog kretanja.");
            }
            reload();
        });
    }

    @FXML
    private void onRecordMovement() {
        if (MovementDialog.show(window(), null)) {
            reload();
        }
    }

    // ---------- proizvodi ----------

    @FXML
    private void onAdjustStock() {
        ProductStock selected = productTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(window(), "Zaliha", "Izaberite proizvod u tabeli.");
            return;
        }
        SimpleForm form = new SimpleForm("Promjena zalihe: " + selected.name(), window());
        TextField delta = form.add("Promjena", new TextField());
        delta.setPromptText("npr. 200 (prijem) ili -50 (izdavanje)");
        TextField reason = form.add("Razlog", new TextField());
        form.addNote("Trenutna zaliha: " + selected.stockQty() + " kom.");
        boolean ok = form.showAndConfirm("Primijeni", () -> {
            int value;
            try {
                value = Integer.parseInt(delta.getText().trim());
            } catch (NumberFormatException e) {
                return "Unesite cijeli broj, npr. 100 ili -20.";
            }
            if (value == 0) {
                return "Promjena ne može biti nula.";
            }
            return selected.stockQty() + value < 0 ? "Zaliha ne može biti negativna." : null;
        });
        if (!ok) {
            return;
        }
        Dialogs.run(window(), () -> {
            stockDao.adjustStock(selected.id(), Integer.parseInt(delta.getText().trim()),
                    SimpleForm.isBlank(reason.getText()) ? null : reason.getText().trim(), Session.user().id());
            reload();
        });
    }
}

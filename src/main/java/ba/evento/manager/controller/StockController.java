package ba.evento.manager.controller;

import ba.evento.manager.dao.EquipmentDao;
import ba.evento.manager.model.Equipment;
import ba.evento.manager.model.EquipmentMovement;
import ba.evento.manager.model.FieldHolding;
import ba.evento.manager.service.Session;
import ba.evento.manager.service.StockService;
import ba.evento.manager.util.Chips;
import ba.evento.manager.util.DataAccessException;
import ba.evento.manager.util.Dialogs;
import ba.evento.manager.util.Formats;
import ba.evento.manager.util.Icons;
import ba.evento.manager.util.Validators;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.stage.Window;

import java.util.function.ToIntFunction;

public class StockController {

    @FXML
    private Node equipmentButtons;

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
    private TableColumn<Equipment, Void> eqDeleteColumn;

    @FXML
    private TableView<FieldHolding> holdingTable;
    @FXML
    private TableColumn<FieldHolding, String> holdCityColumn;
    @FXML
    private TableColumn<FieldHolding, String> holdEquipmentColumn;
    @FXML
    private TableColumn<FieldHolding, Integer> holdQtyColumn;
    @FXML
    private TableColumn<FieldHolding, Void> holdReturnedColumn;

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

    private final EquipmentDao equipmentDao = new EquipmentDao();
    private final StockService stockService = new StockService();

    @FXML
    private void initialize() {
        boolean manager = Session.user().isManager();
        equipmentButtons.setVisible(manager);
        equipmentButtons.setManaged(manager);
        equipmentTable.setEditable(manager);
        eqDeleteColumn.setVisible(manager);
        holdReturnedColumn.setVisible(Session.canRecordEquipment());

        eqNameColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().name()));
        eqCategoryColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(dash(c.getValue().category())));
        number(eqTotalColumn, Equipment::totalQty);
        number(eqFieldColumn, Equipment::fieldQty);
        number(eqWarehouseColumn, Equipment::warehouseQty);

        holdCityColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().cityName()));
        holdEquipmentColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().equipmentName()));
        number(holdQtyColumn, FieldHolding::qty);

        mvDateColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(Formats.date(c.getValue().date())));
        mvEquipmentColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().equipmentName()));
        mvCityColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().cityName()));
        mvTypeColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().type().label()));
        number(mvQtyColumn, EquipmentMovement::qty);
        mvPromotionColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(dash(c.getValue().promotionTitle())));

        holdingTable.setPlaceholder(new Label("Trenutno nema opreme na terenu."));
        movementTable.setPlaceholder(new Label("Nema evidentiranih kretanja."));
        equipmentTable.setPlaceholder(new Label("Nema unesene opreme."));
        setUpEditing();
        eqDeleteColumn.setCellFactory(c -> new DeleteCell());
        holdReturnedColumn.setCellFactory(c -> new ReturnedCell());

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

    private void reload() {
        Dialogs.run(window(), () -> {
            equipmentTable.getItems().setAll(equipmentDao.findAll());
            holdingTable.getItems().setAll(equipmentDao.findFieldHoldings());
            movementTable.getItems().setAll(equipmentDao.findMovements(200));
        });
    }


    private void setUpEditing() {
        eqNameColumn.setCellFactory(TextFieldTableCell.forTableColumn());
        eqNameColumn.setOnEditCommit(e -> saveEdit(e.getRowValue(), e.getNewValue(),
                e.getRowValue().category(), e.getRowValue().totalQty()));
        eqCategoryColumn.setCellFactory(TextFieldTableCell.forTableColumn());
        eqCategoryColumn.setOnEditCommit(e -> saveEdit(e.getRowValue(), e.getRowValue().name(),
                "-".equals(e.getNewValue().trim()) ? null : e.getNewValue(), e.getRowValue().totalQty()));
        eqTotalColumn.setCellFactory(TextFieldTableCell.forTableColumn(Chips.integerConverter()));
        eqTotalColumn.setOnEditCommit(e -> saveEdit(e.getRowValue(), e.getRowValue().name(),
                e.getRowValue().category(), e.getNewValue() == null ? -1 : e.getNewValue()));
    }

    private void saveEdit(Equipment old, String name, String category, int totalQty) {
        Dialogs.run(window(), () -> {
            String error = equipmentError(name, category, totalQty, old.fieldQty());
            if (error != null) {
                throw new IllegalArgumentException(error);
            }
            save(() -> equipmentDao.update(old.id(), Validators.normalize(name), blankToNull(category), totalQty));
        });
        reload();
    }

    private static String equipmentError(String name, String category, int totalQty, int fieldQty) {
        String nameError = Validators.equipmentNameError(name);
        if (nameError != null) {
            return nameError;
        }
        if (!Validators.isBlank(category) && Validators.equipmentNameError(category) != null) {
            return "Kategorija mora imati najmanje dva znaka i barem jedno slovo, npr. Stalci.";
        }
        if (totalQty < 0) {
            return "Količina mora biti cijeli broj, npr. 10.";
        }
        if (totalQty < fieldQty) {
            return "Ukupna količina ne može biti manja od količine na terenu (" + fieldQty + ").";
        }
        return null;
    }

    private static void save(Runnable write) {
        try {
            write.run();
        } catch (DataAccessException e) {
            throw new IllegalArgumentException("Oprema s tim nazivom već postoji.");
        }
    }

    private static String blankToNull(String text) {
        return Validators.isBlank(text) ? null : Validators.normalize(text);
    }

    private final class DeleteCell extends TableCell<Equipment, Void> {

        private final Button button = new Button();

        DeleteCell() {
            button.setGraphic(Icons.of("trash", 17));
            button.getStyleClass().add("row-delete");
            button.setAccessibleText("Obriši opremu");
            button.setTooltip(new Tooltip("Obriši ovaj red"));
            button.setOnAction(e -> deleteEquipment(getTableRow().getItem()));
            setAlignment(Pos.CENTER);
        }

        @Override
        protected void updateItem(Void item, boolean empty) {
            super.updateItem(item, empty);
            setGraphic(empty ? null : button);
        }
    }

    private final class ReturnedCell extends TableCell<FieldHolding, Void> {

        private final CheckBox box = new CheckBox();

        ReturnedCell() {
            box.setAccessibleText("Oprema je vraćena");
            box.setOnAction(e -> {
                FieldHolding holding = getTableRow().getItem();
                Dialogs.run(window(), () -> stockService.returnAll(holding));
                box.setSelected(false);
                reload();
            });
            setAlignment(Pos.CENTER);
        }

        @Override
        protected void updateItem(Void item, boolean empty) {
            super.updateItem(item, empty);
            setGraphic(empty ? null : box);
        }
    }


    @FXML
    private void onNewEquipment() {
        SimpleForm form = new SimpleForm("Nova oprema", window());
        TextField name = form.add("Naziv", new TextField());
        TextField category = form.add("Kategorija", new TextField());
        TextField total = form.add("Ukupna količina", new TextField("0"));
        boolean ok = form.showAndConfirm("Spremi", () -> equipmentError(name.getText(), category.getText(),
                Validators.parseQuantity(total.getText()).orElse(-1), 0));
        if (!ok) {
            return;
        }
        Dialogs.run(window(), () -> {
            save(() -> equipmentDao.insert(Validators.normalize(name.getText()), blankToNull(category.getText()),
                    Validators.parseQuantity(total.getText()).orElseThrow()));
            reload();
        });
    }

    private void deleteEquipment(Equipment equipment) {
        if (equipment.fieldQty() > 0) {
            Dialogs.warning(window(), "\"" + equipment.name() + "\" je još na terenu (" + equipment.fieldQty()
                    + " kom). Prvo označite da je vraćena.");
            return;
        }
        if (Dialogs.confirm(window(), "Brisanje", "Obrisati \"" + equipment.name()
                + "\"? Historija kretanja ostaje sačuvana.")) {
            Dialogs.run(window(), () -> {
                equipmentDao.delete(equipment.id());
                reload();
            });
        }
    }

    @FXML
    private void onRecordMovement() {
        if (MovementDialog.show(window(), null)) {
            reload();
        }
    }
}
package ba.evento.manager.controller;

import ba.evento.manager.dao.EquipmentDao;
import ba.evento.manager.model.EquipmentMovement;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.Formats;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public class EquipmentTabController {

    @FXML
    private TableView<EquipmentMovement> table;
    @FXML
    private TableColumn<EquipmentMovement, String> dateColumn;
    @FXML
    private TableColumn<EquipmentMovement, String> equipmentColumn;
    @FXML
    private TableColumn<EquipmentMovement, String> typeColumn;
    @FXML
    private TableColumn<EquipmentMovement, Integer> qtyColumn;
    @FXML
    private TableColumn<EquipmentMovement, String> noteColumn;
    @FXML
    private Button addButton;

    private final EquipmentDao dao = new EquipmentDao();

    private final ObservableList<EquipmentMovement> items = FXCollections.observableArrayList();
    private Promotion promotion;

    @FXML
    private void initialize() {
        dateColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(Formats.date(c.getValue().date())));        equipmentColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().equipmentName()));
        typeColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().type().label()));
        qtyColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().qty()));
        noteColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().note() == null ? "" : c.getValue().note()));
        table.setItems(items);
        table.setPlaceholder(new Label("Za ovu promociju nije evidentirano kretanje opreme."));
    }



    public void show(Promotion promotion, boolean editable) {
        this.promotion = promotion;
        items.setAll(dao.findMovementsByPromotion(promotion.id()));
        boolean canRecord = editable && Session.canRecordEquipment();
        addButton.setVisible(canRecord);
        addButton.setManaged(canRecord);
    }


    @FXML
    private void onAdd() {
        if (MovementDialog.show(table.getScene().getWindow(), promotion)) {
            show(promotion, true);
        }
    }
}

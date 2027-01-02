package ba.evento.manager.controller;

import ba.evento.manager.dao.EquipmentDao;
import ba.evento.manager.model.Equipment;
import ba.evento.manager.model.MovementType;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.service.StockService;
import ba.evento.manager.util.DateInputs;
import ba.evento.manager.util.Dialogs;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.time.LocalDate;

final class MovementDialog {

    private MovementDialog() {
    }


    static boolean show(Window owner, Promotion promotion) {
        EquipmentDao equipmentDao = new EquipmentDao();
        SimpleForm form = new SimpleForm("Evidencija kretanja opreme", owner);

        ComboBox<Equipment> equipment = form.add("Oprema", new ComboBox<>());
        equipment.getItems().setAll(equipmentDao.findAll());
        ComboBox<MovementType> type = form.add("Vrsta", new ComboBox<>());
        type.getItems().setAll(MovementType.values());
        type.setValue(MovementType.POSLANO);

        ComboBox<EquipmentDao.CityOption> city = new ComboBox<>();
        if (promotion == null) {
            form.add("Grad", city);
            city.getItems().setAll(equipmentDao.findCities());
        } else {
            form.add("Promocija", new Label(promotion.title()));
        }
        TextField qty = form.add("Količina", new TextField("1"));
        DatePicker date = form.add("Datum", DateInputs.create(LocalDate.now()));        TextField note = form.add("Napomena", new TextField());
        equipment.setMaxWidth(Double.MAX_VALUE);
        type.setMaxWidth(Double.MAX_VALUE);
        city.setMaxWidth(Double.MAX_VALUE);

        boolean confirmed = form.showAndConfirm("Evidentiraj", () -> {
            if (equipment.getValue() == null) {
                return "Izaberite opremu.";
            }
            if (promotion == null && city.getValue() == null) {
                return "Izaberite grad.";
            }
            if (DateInputs.commit(date) == null) {
                return "Unesite datum u formatu " + DateInputs.FORMAT_HINT + ".";
            }
            int amount = SimpleForm.parseQty(qty.getText());
            if (amount < 0) {
                return "Količina mora biti cijeli broj.";
            }
            long cityId = promotion != null ? promotion.cityId() : city.getValue().id();
            long equipmentId = equipment.getValue().id();
            int warehouse = equipmentDao.totalQty(equipmentId) - equipmentDao.fieldQty(equipmentId);
            return StockService.validateMovement(type.getValue(), amount, warehouse,
                    equipmentDao.fieldQtyInCity(equipmentId, cityId));
        });
        if (!confirmed) {
            return false;
        }

        long cityId = promotion != null ? promotion.cityId() : city.getValue().id();
        Long promotionId = promotion != null ? promotion.id() : null;
        String noteText = SimpleForm.isBlank(note.getText()) ? null : note.getText().trim();
        boolean[] saved = {false};
        Dialogs.run(owner, () -> {
            new StockService().recordMovement(equipment.getValue().id(), promotionId, cityId, type.getValue(),
                    SimpleForm.parseQty(qty.getText()), date.getValue(), noteText);
            saved[0] = true;
        });
        return saved[0];
    }
}

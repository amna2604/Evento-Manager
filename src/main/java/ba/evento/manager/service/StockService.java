package ba.evento.manager.service;

import ba.evento.manager.dao.EquipmentDao;
import ba.evento.manager.model.MovementType;

import java.time.LocalDate;

public class StockService {

    private final EquipmentDao equipmentDao = new EquipmentDao();

    public static String validateMovement(MovementType type, int qty, int warehouseQty, int cityQty) {
        if (qty <= 0) {
            return "Količina mora biti veća od nule.";
        }
        if (type == MovementType.POSLANO && qty > warehouseQty) {
            return "U skladištu ima samo " + warehouseQty + " kom.";
        }
        if (type == MovementType.VRACENO && qty > cityQty) {
            return "U ovom gradu je zaduženo samo " + cityQty + " kom.";
        }
        return null;
    }
    public void recordMovement(long equipmentId, Long promotionId, long cityId, MovementType type, int qty,
                               LocalDate date, String note) {
        int warehouse = equipmentDao.totalQty(equipmentId) - equipmentDao.fieldQty(equipmentId);
        int inCity = equipmentDao.fieldQtyInCity(equipmentId, cityId);
        String error = validateMovement(type, qty, warehouse, inCity);
        if (error != null) {
            throw new IllegalArgumentException(error);
        }
        equipmentDao.addMovement(equipmentId, promotionId, cityId, type, qty, date, note, Session.user().id());
    }


}

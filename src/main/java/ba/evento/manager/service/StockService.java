package ba.evento.manager.service;

import ba.evento.manager.dao.EquipmentDao;
import ba.evento.manager.dao.EquipmentDao.OpenLoan;
import ba.evento.manager.model.FieldHolding;
import ba.evento.manager.model.MovementType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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
        requirePermission();
        int warehouse = equipmentDao.totalQty(equipmentId) - equipmentDao.fieldQty(equipmentId);
        int inCity = equipmentDao.fieldQtyInCity(equipmentId, cityId);
        String error = validateMovement(type, qty, warehouse, inCity);
        if (error != null) {
            throw new IllegalArgumentException(error);
        }
        equipmentDao.addMovement(equipmentId, promotionId, cityId, type, qty, date, note, Session.user().id());
    }

    public void returnAll(FieldHolding holding) {
        requirePermission();
        int inCity = equipmentDao.fieldQtyInCity(holding.equipmentId(), holding.cityId());
        List<OpenLoan> returns = splitReturn(inCity,
                equipmentDao.findOpenLoans(holding.equipmentId(), holding.cityId()));
        equipmentDao.addReturns(holding.equipmentId(), holding.cityId(), returns, LocalDate.now(), Session.user().id());
    }

    static List<OpenLoan> splitReturn(int qty, List<OpenLoan> loans) {
        List<OpenLoan> result = new ArrayList<>();
        int left = qty;
        for (OpenLoan loan : loans) {
            int part = Math.min(left, loan.qty());
            if (part > 0) {
                result.add(new OpenLoan(loan.promotionId(), part));
                left -= part;
            }
        }
        return result;
    }

    private static void requirePermission() {
        if (!Session.canRecordEquipment()) {
            throw new IllegalArgumentException("Kretanje opreme može evidentirati samo menadžer.");
        }
    }

}
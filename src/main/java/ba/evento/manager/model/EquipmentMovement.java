package ba.evento.manager.model;

import java.time.LocalDate;

public record EquipmentMovement(
        long id,
        long equipmentId,
        String equipmentName,
        Long promotionId,
        String promotionTitle,
        long cityId,
        String cityName,
        MovementType type,
        int qty,
        LocalDate date,
        String note) {
}

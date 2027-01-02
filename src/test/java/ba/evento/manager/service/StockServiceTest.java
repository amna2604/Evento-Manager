package ba.evento.manager.service;

import ba.evento.manager.model.MovementType;

import org.junit.jupiter.api.Test;
import ba.evento.manager.dao.EquipmentDao.OpenLoan;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockServiceTest {

    @Test
    void canSendWhatIsInWarehouse() {
        assertNull(StockService.validateMovement(MovementType.POSLANO, 5, 5, 0));
    }

    @Test
    void cannotSendMoreThanWarehouseHas() {
        String error = StockService.validateMovement(MovementType.POSLANO, 6, 5, 0);
        assertNotNull(error);
        assertTrue(error.contains("5"));
    }

    @Test
    void cannotReturnMoreThanCityHolds() {
        assertNotNull(StockService.validateMovement(MovementType.VRACENO, 3, 10, 2));
        assertNull(StockService.validateMovement(MovementType.VRACENO, 2, 10, 2));
    }

    @Test
    void quantityMustBePositive() {
        assertNotNull(StockService.validateMovement(MovementType.POSLANO, 0, 5, 5));
    }


    @Test
    void returnIsSplitByPromotion() {
        List<OpenLoan> loans = List.of(new OpenLoan(1L, 2), new OpenLoan(null, 3), new OpenLoan(7L, 4));
        assertEquals(loans, StockService.splitReturn(9, loans));
        assertEquals(List.of(new OpenLoan(1L, 2), new OpenLoan(null, 1)), StockService.splitReturn(3, loans));
        assertEquals(List.of(), StockService.splitReturn(0, loans));
    }
}

package ba.evento.manager.service;

import ba.evento.manager.model.MovementType;
import org.junit.jupiter.api.Test;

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
}

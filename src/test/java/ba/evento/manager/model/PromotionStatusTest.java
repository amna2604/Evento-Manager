package ba.evento.manager.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PromotionStatusTest {

    @Test
    void coordinatorCanOnlyStartPromotion() {
        assertEquals(List.of(PromotionStatus.U_TOKU), PromotionStatus.PLANIRANA.allowedNext(Role.KOORDINATOR));
        assertTrue(PromotionStatus.U_TOKU.allowedNext(Role.KOORDINATOR).isEmpty());
    }

    @Test
    void promotionIsNeverFinishedManually() {
        for (PromotionStatus status : PromotionStatus.values()) {
            assertFalse(status.allowedNext(Role.MENADZER).contains(PromotionStatus.ZAVRSENA), status.name());
            assertFalse(status.allowedNext(Role.KOORDINATOR).contains(PromotionStatus.ZAVRSENA), status.name());
        }
    }

    @Test
    void managerCanCancelAndRestore() {
        assertTrue(PromotionStatus.PLANIRANA.allowedNext(Role.MENADZER).contains(PromotionStatus.OTKAZANA));
        assertEquals(List.of(PromotionStatus.OTKAZANA), PromotionStatus.U_TOKU.allowedNext(Role.MENADZER));
        assertEquals(List.of(PromotionStatus.PLANIRANA), PromotionStatus.OTKAZANA.allowedNext(Role.MENADZER));
        assertTrue(PromotionStatus.OTKAZANA.allowedNext(Role.KOORDINATOR).isEmpty());
    }

    @Test
    void finishedPromotionHasNoNextStatus() {
        assertTrue(PromotionStatus.ZAVRSENA.allowedNext(Role.MENADZER).isEmpty());
    }

    @Test
    void reportStatusRules() {
        assertTrue(ReportStatus.NACRT.isEditable());
        assertTrue(ReportStatus.VRACEN.isEditable());
        assertFalse(ReportStatus.PREDAN.isEditable());
        assertFalse(ReportStatus.ODOBREN.isEditable());
        assertTrue(ReportStatus.PREDAN.canBeReviewed());
        assertFalse(ReportStatus.NACRT.canBeReviewed());
    }

    @Test
    void approvedReportLocksPromotion() {
        Promotion open = promotion(PromotionStatus.U_TOKU, ReportStatus.PREDAN);
        Promotion approved = promotion(PromotionStatus.U_TOKU, ReportStatus.ODOBREN);
        Promotion cancelled = promotion(PromotionStatus.OTKAZANA, null);
        assertFalse(open.isLocked());
        assertTrue(approved.isLocked());
        assertTrue(cancelled.isLocked());
    }

    @Test
    void promotionKnowsWhenItNeedsMorePromoters() {
        Promotion p = promotion(PromotionStatus.PLANIRANA, null);
        assertTrue(p.needsMorePromoters());
        Promotion full = new Promotion(1, "Test", 1, "K", 1, "Zenica", null, java.time.LocalDate.now(),
                PromotionStatus.PLANIRANA, null, null, null, null, 2, java.math.BigDecimal.valueOf(40), 2);
        assertFalse(full.needsMorePromoters());
    }

    private static Promotion promotion(PromotionStatus status, ReportStatus report) {
        return new Promotion(1, "Test", 1, "K", 1, "Zenica", null, java.time.LocalDate.now(), status,
                null, null, null, report, 2, java.math.BigDecimal.valueOf(40), 0);
    }
}

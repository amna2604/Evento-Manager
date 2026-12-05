package ba.evento.manager.service;

import ba.evento.manager.model.Notification;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.model.PromotionStatus;
import ba.evento.manager.model.Role;
import ba.evento.manager.model.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);
    private static final User MANAGER = new User(1, "m", "", "Menadžer", Role.MENADZER, null, null, true);
    private static final User COORDINATOR = new User(2, "k", "", "Koordinator", Role.KOORDINATOR, 5L, "Zenica", true);

    private static Promotion promotion(long id, Long coordinatorId, LocalDate date, PromotionStatus status) {
        return new Promotion(id, "Konzum – Zenica", 1, "Konzum", 5, "Zenica", null, date, status,
                coordinatorId, null, null, null, 2, BigDecimal.valueOf(40), 0);
    }

    @Test
    void managerGetsNoNotificationsYet() {
        List<Notification> result = NotificationService.build(MANAGER, List.of(
                promotion(1, 2L, TODAY.plusDays(5), PromotionStatus.PLANIRANA)), TODAY);
        assertTrue(result.isEmpty());
    }

    @Test
    void coordinatorIsToldAboutAssignedPromotion() {
        List<Notification> result = NotificationService.build(COORDINATOR, List.of(
                promotion(1, 2L, TODAY.plusDays(10), PromotionStatus.PLANIRANA)), TODAY);
        assertEquals(1, result.size());
        assertTrue(result.get(0).text().startsWith("Dodijeljena vam je promocija"));
        assertEquals(1L, result.get(0).promotionId());
    }

    @Test
    void coordinatorGetsReminderForTodayAndTomorrow() {
        List<Notification> result = NotificationService.build(COORDINATOR, List.of(
                promotion(1, 2L, TODAY, PromotionStatus.PLANIRANA),
                promotion(2, 2L, TODAY.plusDays(1), PromotionStatus.PLANIRANA)), TODAY);
        assertEquals(2, result.size());
        assertTrue(result.get(0).text().startsWith("Promocija je danas"));
        assertTrue(result.get(1).text().startsWith("Promocija je sutra"));
    }

    @Test
    void coordinatorDoesNotSeeOthersPastOrCancelledPromotions() {
        List<Notification> result = NotificationService.build(COORDINATOR, List.of(
                promotion(1, 99L, TODAY.plusDays(3), PromotionStatus.PLANIRANA),   // tudja
                promotion(2, null, TODAY.plusDays(3), PromotionStatus.PLANIRANA),  // bez koordinatora
                promotion(3, 2L, TODAY.minusDays(3), PromotionStatus.PLANIRANA),   // prosla
                promotion(4, 2L, TODAY.plusDays(3), PromotionStatus.OTKAZANA)), TODAY);
        assertTrue(result.isEmpty());
    }
}
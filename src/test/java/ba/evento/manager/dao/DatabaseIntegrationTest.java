package ba.evento.manager.dao;

import ba.evento.manager.model.User;
import ba.evento.manager.util.Database;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.model.PromotionStatus;
import ba.evento.manager.model.Report;
import ba.evento.manager.model.ReportStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "EVENTO_DB_URL", matches = ".+")
class DatabaseIntegrationTest {

    @BeforeAll
    static void setUp() {
        Database.initialize();
    }

    @Test
    void demoDataIsSeededOnlyOnce() {
        int users = new UserDao().count();
        Database.initialize();
        assertEquals(users, new UserDao().count());
        assertTrue(users >= 2);
    }

    @Test
    void twoManagersAreAvailableInDemoData() {
        assertTrue(new UserDao().findAll().stream().filter(User::isManager).count() >= 2);
    }

    @Test
    void citiesAndClientsAreSeeded() {
        Assertions.assertFalse(new CityDao().findAll().isEmpty());
        Assertions.assertFalse(new ClientDao().findAll().isEmpty());
    }

    @Test
    void userCanBeFoundByUsername() {
        assertTrue(new UserDao().findByUsername("menadzer").isPresent());
        assertTrue(new UserDao().findByUsername("nepostoji").isEmpty());
    }
    @Test
    void reportReviewFlowCompletesPromotion() {
        long managerId = new UserDao().findByUsername("menadzer").orElseThrow().id();
        long clientId = new ClientDao().findAll().get(0).id();
        long cityId = new CityDao().findAll().get(0).id();
        PromotionDao promotionDao = new PromotionDao();
        ReportDao reportDao = new ReportDao();
        long promotionId = promotionDao.insert(Promotion.create("Test izvještaja", clientId, cityId, "Test lokacija",
                LocalDate.now(), null, "Napomena", 1, new BigDecimal("30.00")), managerId);

        reportDao.saveSummary(promotionId, managerId, "Promocija je prošla dobro.");
        reportDao.submit(promotionId);
        assertEquals(ReportStatus.PREDAN, reportDao.findByPromotion(promotionId).orElseThrow().status());

        reportDao.review(promotionId, ReportStatus.VRACEN, managerId, "Dopuni podatke o prodaji.");
        Report returned = reportDao.findByPromotion(promotionId).orElseThrow();
        assertEquals(ReportStatus.VRACEN, returned.status());
        assertEquals("Dopuni podatke o prodaji.", returned.managerComment());
        assertNotEquals(PromotionStatus.ZAVRSENA, promotionDao.findById(promotionId).orElseThrow().status());

        reportDao.submit(promotionId);
        assertNull(reportDao.findByPromotion(promotionId).orElseThrow().managerComment());

        reportDao.review(promotionId, ReportStatus.ODOBREN, managerId, null);
        assertEquals(ReportStatus.ODOBREN, reportDao.findByPromotion(promotionId).orElseThrow().status());
        assertEquals(PromotionStatus.ZAVRSENA, promotionDao.findById(promotionId).orElseThrow().status());

        promotionDao.delete(promotionId);
    }
}
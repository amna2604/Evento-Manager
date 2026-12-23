package ba.evento.manager.dao;

import ba.evento.manager.model.User;
import ba.evento.manager.util.Database;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.model.PromotionStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    void promotionCanBeInsertedAndUpdated() {
        PromotionDao dao = new PromotionDao();
        long managerId = new UserDao().findByUsername("menadzer").orElseThrow().id();
        long clientId = new ClientDao().findAll().get(0).id();
        long cityId = new CityDao().findAll().get(0).id();

        long id = dao.insert(Promotion.create("Test promocija", clientId, cityId, "Test lokacija",
                        LocalDate.now().plusDays(3), null, "Uniforma: crna majica", 3, new BigDecimal("45.00")),
                managerId);

        Promotion saved = dao.findById(id).orElseThrow();
        assertEquals("Test promocija", saved.title());
        assertEquals(PromotionStatus.PLANIRANA, saved.status());
        assertEquals(3, saved.requiredPromoters());
        assertEquals(0, new BigDecimal("45.00").compareTo(saved.allowance()));

        dao.update(new Promotion(id, "Izmijenjena promocija", clientId, null, cityId, null, "Nova lokacija",
                saved.date(), saved.status(), null, null, "Nove napomene", saved.reportStatus(),
                5, new BigDecimal("60.00"), 0));

        Promotion updated = dao.findById(id).orElseThrow();
        assertEquals("Izmijenjena promocija", updated.title());
        assertEquals(5, updated.requiredPromoters());
        assertEquals(0, new BigDecimal("60.00").compareTo(updated.allowance()));

        dao.delete(id);
        assertTrue(dao.findById(id).isEmpty());
    }
}
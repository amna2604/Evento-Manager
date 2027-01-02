package ba.evento.manager.dao;

import ba.evento.manager.model.MovementType;
import ba.evento.manager.model.Role;
import ba.evento.manager.model.SalesGrouping;
import ba.evento.manager.model.User;
import ba.evento.manager.util.Database;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.model.PromotionStatus;
import ba.evento.manager.model.PromotionProduct;

import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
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
    @Test
    void promotionProductCanBeAddedAndUpdated() {
        long managerId = new UserDao().findByUsername("menadzer").orElseThrow().id();
        long clientId = new ClientDao().findAll().get(0).id();
        long cityId = new CityDao().findAll().get(0).id();
        PromotionDao promotionDao = new PromotionDao();
        long promotionId = promotionDao.insert(Promotion.create("Test prodaje", clientId, cityId, "Test lokacija",
                LocalDate.now().plusDays(3), null, "Napomena", 2, new BigDecimal("30.00")), managerId);

        PromotionProductDao dao = new PromotionProductDao();
        long productId = new ProductDao().findAll().get(0).id();
        long id = dao.add(promotionId, productId);

        PromotionProduct added = dao.findByPromotion(promotionId).get(0);
        assertEquals(id, added.id());
        assertEquals(0, added.soldQty());

        dao.update(added.withQuantities(50, 30, 10, 4, 20));
        PromotionProduct updated = dao.findByPromotion(promotionId).get(0);
        assertEquals(50, updated.sentQty());
        assertEquals(30, updated.soldQty());
        assertEquals(10, updated.freeSent());
        assertEquals(4, updated.freeGiven());
        assertEquals(20, updated.remainingQty());

        promotionDao.delete(promotionId);
        assertTrue(dao.findByPromotion(promotionId).isEmpty());
    }

    @Test
    void userWithPhotoCanBeInsertedUpdatedAndDeleted() {
        UserDao dao = new UserDao();
        long cityId = new CityDao().findAll().get(0).id();
        long id = dao.insert("test.brisanje", "hash", "Test Brisanje", Role.KOORDINATOR, cityId, "slika.jpg");
        assertEquals("slika.jpg", dao.findById(id).orElseThrow().photo());

        dao.update(id, "Test Izmjena", Role.KOORDINATOR, cityId, false, "nova.jpg");
        assertEquals("nova.jpg", dao.findById(id).orElseThrow().photo());

        // brisanje koordinatora ne briše promociju, samo ostaje bez koordinatora
        PromotionDao promotions = new PromotionDao();
        long managerId = dao.findByUsername("menadzer").orElseThrow().id();
        long promotionId = promotions.insert(Promotion.create("Test koordinator", new ClientDao().findAll().get(0).id(),
                cityId, null, LocalDate.now(), id, null, 1, BigDecimal.TEN), managerId);
        assertEquals(1, dao.countOpenPromotions(id));
        dao.delete(id);
        assertTrue(dao.findById(id).isEmpty());
        assertEquals(null, promotions.findById(promotionId).orElseThrow().coordinatorId());
        promotions.delete(promotionId);
    }

    @Test
    void returnedEquipmentLeavesHoldingsButStaysInHistory() {
        EquipmentDao dao = new EquipmentDao();
        long managerId = new UserDao().findByUsername("menadzer").orElseThrow().id();
        long cityId = new CityDao().findAll().get(0).id();
        String name = "Test oprema " + System.nanoTime();
        dao.insert(name, null, 5);
        long id = dao.findAll().stream().filter(e -> e.name().equals(name)).findFirst().orElseThrow().id();
        dao.addMovement(id, null, cityId, MovementType.POSLANO, 3, LocalDate.now(), null, managerId);
        assertEquals(1, dao.findFieldHoldings().stream().filter(h -> h.equipmentId() == id).count());

        dao.addReturns(id, cityId, dao.findOpenLoans(id, cityId), LocalDate.now(), managerId);
        assertEquals(0, dao.findFieldHoldings().stream().filter(h -> h.equipmentId() == id).count());
        assertEquals(2, dao.findMovements(1000).stream().filter(m -> m.equipmentId() == id).count());

        // obrisana oprema nestaje iz tabele, historija ostaje, a ponovni unos je vraća
        dao.delete(id);
        assertTrue(dao.findAll().stream().noneMatch(e -> e.id() == id));
        assertEquals(2, dao.findMovements(1000).stream().filter(m -> m.equipmentId() == id).count());
        dao.insert(name, "Stalci", 8);
        assertEquals(8, dao.findAll().stream().filter(e -> e.id() == id).findFirst().orElseThrow().totalQty());
        dao.delete(id);
    }

    @Test
    void reportsByClientAndSalesRunForEveryFilter() {
        StatsDao dao = new StatsDao();
        LocalDate from = LocalDate.now().minusYears(1);
        LocalDate to = LocalDate.now().plusYears(1);
        long cityId = new CityDao().findAll().get(0).id();
        long clientId = new ClientDao().findAll().get(0).id();
        assertFalse(dao.completedByClient(from, to, null, null).isEmpty());
        for (Long city : new Long[]{null, cityId}) {
            for (Long client : new Long[]{null, clientId}) {
                assertDoesNotThrow(() -> dao.completedByClient(from, to, city, client));
                for (SalesGrouping grouping : SalesGrouping.values()) {
                    assertDoesNotThrow(() -> dao.sales(from, to, city, client, grouping));
                }
            }
        }
    }
}

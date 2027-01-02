package ba.evento.manager.dao;

import ba.evento.manager.model.Equipment;
import ba.evento.manager.model.EquipmentMovement;
import ba.evento.manager.model.FieldHolding;
import ba.evento.manager.model.MovementType;
import ba.evento.manager.util.Jdbc;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class EquipmentDao {

    public record CityOption(long id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    /** Količina opreme koja je na terenu zbog jedne promocije (promotionId je null ako nije vezana za promociju). */
    public record OpenLoan(Long promotionId, int qty) {
    }

    private static final String FIELD_QTY = """
            (SELECT COALESCE(SUM(CASE WHEN m.movement_type = 'POSLANO' THEN m.qty ELSE -m.qty END), 0)
               FROM equipment_movements m WHERE m.equipment_id = e.id)""";

    private static final String MOVEMENT_SELECT = """
            SELECT m.id, m.equipment_id, m.promotion_id, m.city_id, m.movement_type, m.qty, m.moved_on, m.note,
                   e.name AS equipment_name, ci.name AS city_name, p.title AS promotion_title
            FROM equipment_movements m
            JOIN equipment e ON e.id = m.equipment_id
            JOIN cities ci ON ci.id = m.city_id
            LEFT JOIN promotions p ON p.id = m.promotion_id
            """;

    private static EquipmentMovement mapMovement(ResultSet rs) throws SQLException {
        return new EquipmentMovement(
                rs.getLong("id"),
                rs.getLong("equipment_id"),
                rs.getString("equipment_name"),
                Jdbc.nullableLong(rs, "promotion_id"),
                rs.getString("promotion_title"),
                rs.getLong("city_id"),
                rs.getString("city_name"),
                MovementType.valueOf(rs.getString("movement_type")),
                rs.getInt("qty"),
                rs.getDate("moved_on").toLocalDate(),
                rs.getString("note"));
    }

    private static int number(String sql, Object... params) {
        List<Integer> result = Jdbc.query(sql, rs -> rs.getInt(1), params);
        return result.isEmpty() ? 0 : result.get(0);
    }

    public List<Equipment> findAll() {
        return Jdbc.query("SELECT e.id, e.name, e.category, e.total_qty, " + FIELD_QTY
                        + " AS field_qty FROM equipment e WHERE e.active = 1 ORDER BY e.name",
                rs -> new Equipment(
                        rs.getLong("id"),
                        rs.getString("name"),
                        rs.getString("category"),
                        rs.getInt("total_qty"),
                        rs.getInt("field_qty")));
    }

    public void insert(String name, String category, int totalQty) {
        int restored = Jdbc.update("UPDATE equipment SET name = ?, category = ?, total_qty = ?, active = 1 "
                + "WHERE name = ? AND active = 0", name, category, totalQty, name);
        if (restored > 0) {
            return;
        }
        Jdbc.update("INSERT INTO equipment (name, category, total_qty) VALUES (?, ?, ?)",
                name, category, totalQty);
    }

    public void update(long id, String name, String category, int totalQty) {
        Jdbc.update("UPDATE equipment SET name = ?, category = ?, total_qty = ? WHERE id = ?",
                name, category, totalQty, id);
    }

    public void delete(long id) {
        int movements = Jdbc.count("SELECT COUNT(*) FROM equipment_movements WHERE equipment_id = ?", id);
        if (movements == 0) {
            Jdbc.update("DELETE FROM equipment WHERE id = ?", id);
        } else {
            Jdbc.update("UPDATE equipment SET active = 0 WHERE id = ?", id);
        }
    }

    public int totalQty(long equipmentId) {
        return number("SELECT total_qty FROM equipment WHERE id = ?", equipmentId);
    }

    public int fieldQty(long equipmentId) {
        return number("""
                SELECT COALESCE(SUM(CASE WHEN movement_type = 'POSLANO' THEN qty ELSE -qty END), 0)
                FROM equipment_movements WHERE equipment_id = ?""", equipmentId);
    }

    public int fieldQtyInCity(long equipmentId, long cityId) {
        return number("""
                SELECT COALESCE(SUM(CASE WHEN movement_type = 'POSLANO' THEN qty ELSE -qty END), 0)
                FROM equipment_movements WHERE equipment_id = ? AND city_id = ?""", equipmentId, cityId);
    }

    public void addMovement(long equipmentId, Long promotionId, long cityId, MovementType type, int qty,
                            LocalDate date, String note, long userId) {
        Jdbc.update("""
                INSERT INTO equipment_movements
                    (equipment_id, promotion_id, city_id, movement_type, qty, moved_on, note, user_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)""",
                equipmentId, promotionId, cityId, type.name(), qty, Date.valueOf(date), note, userId);
    }

    public void addReturns(long equipmentId, long cityId, List<OpenLoan> loans, LocalDate date, long userId) {
        Jdbc.inTransaction(con -> {
            for (OpenLoan loan : loans) {
                Jdbc.update(con, """
                        INSERT INTO equipment_movements
                            (equipment_id, promotion_id, city_id, movement_type, qty, moved_on, user_id)
                        VALUES (?, ?, ?, ?, ?, ?, ?)""",
                        equipmentId, loan.promotionId(), cityId, MovementType.VRACENO, loan.qty(), date, userId);
            }
        });
    }

    public List<OpenLoan> findOpenLoans(long equipmentId, long cityId) {
        return Jdbc.query("""
                SELECT promotion_id, SUM(CASE WHEN movement_type = 'POSLANO' THEN qty ELSE -qty END) AS open_qty
                FROM equipment_movements WHERE equipment_id = ? AND city_id = ?
                GROUP BY promotion_id HAVING open_qty > 0
                ORDER BY MIN(moved_on)""",
                rs -> new OpenLoan(Jdbc.nullableLong(rs, "promotion_id"), rs.getInt("open_qty")),
                equipmentId, cityId);
    }

    public List<EquipmentMovement> findMovements(int limit) {
        return Jdbc.query(MOVEMENT_SELECT + " ORDER BY m.moved_on DESC, m.id DESC LIMIT ?",
                EquipmentDao::mapMovement, limit);
    }

    public List<EquipmentMovement> findMovementsByPromotion(long promotionId) {
        return Jdbc.query(MOVEMENT_SELECT + " WHERE m.promotion_id = ? ORDER BY m.moved_on DESC, m.id DESC",
                EquipmentDao::mapMovement, promotionId);
    }

    public List<FieldHolding> findFieldHoldings() {
        return Jdbc.query("""
                SELECT m.city_id, ci.name AS city_name, m.equipment_id, e.name AS equipment_name,
                       SUM(CASE WHEN m.movement_type = 'POSLANO' THEN m.qty ELSE -m.qty END) AS qty
                FROM equipment_movements m
                JOIN cities ci ON ci.id = m.city_id
                JOIN equipment e ON e.id = m.equipment_id
                GROUP BY m.city_id, ci.name, m.equipment_id, e.name
                HAVING SUM(CASE WHEN m.movement_type = 'POSLANO' THEN m.qty ELSE -m.qty END) > 0
                ORDER BY ci.name, e.name""",
                rs -> new FieldHolding(
                        rs.getLong("city_id"),
                        rs.getString("city_name"),
                        rs.getLong("equipment_id"),
                        rs.getString("equipment_name"),
                        rs.getInt("qty")));
    }

    public List<CityOption> findCities() {
        return Jdbc.query("SELECT id, name FROM cities ORDER BY name",
                rs -> new CityOption(rs.getLong("id"), rs.getString("name")));
    }

}
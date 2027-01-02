package ba.evento.manager.dao;

import ba.evento.manager.model.Promotion;
import ba.evento.manager.model.PromotionStatus;
import ba.evento.manager.model.ReportStatus;
import ba.evento.manager.util.Jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class PromotionDao {

    private static final String SELECT = """
            SELECT p.id, p.title, p.client_id, p.city_id, p.location, p.promo_date, p.status,
                   p.coordinator_id, p.notes, p.required_promoters, p.allowance,
                   (SELECT COUNT(*) FROM promotion_promoters pp WHERE pp.promotion_id = p.id) AS assigned_promoters,
                   cl.name AS client_name, ci.name AS city_name,
                   u.full_name AS coordinator_name, r.status AS report_status
            FROM promotions p
            JOIN clients cl ON cl.id = p.client_id
            JOIN cities ci ON ci.id = p.city_id
            LEFT JOIN users u ON u.id = p.coordinator_id
            LEFT JOIN reports r ON r.promotion_id = p.id
            """;

    private static Promotion map(ResultSet rs) throws SQLException {
        String reportStatus = rs.getString("report_status");
        return new Promotion(
                rs.getLong("id"),
                rs.getString("title"),
                rs.getLong("client_id"),
                rs.getString("client_name"),
                rs.getLong("city_id"),
                rs.getString("city_name"),
                rs.getString("location"),
                Jdbc.date(rs, "promo_date"),
                PromotionStatus.valueOf(rs.getString("status")),
                Jdbc.nullableLong(rs, "coordinator_id"),
                rs.getString("coordinator_name"),
                rs.getString("notes"),
                reportStatus == null ? null : ReportStatus.valueOf(reportStatus),
                rs.getInt("required_promoters"),
                rs.getBigDecimal("allowance"),
                rs.getInt("assigned_promoters"));
    }

    /** Sve promocije, ili samo one iz jednog grada (za koordinatora). */
    public List<Promotion> findAll(Long cityId) {
        if (cityId == null) {
            return Jdbc.query(SELECT + " ORDER BY p.promo_date DESC, p.id DESC", PromotionDao::map);
        }
        return Jdbc.query(SELECT + " WHERE p.city_id = ? ORDER BY p.promo_date DESC, p.id DESC",
                PromotionDao::map, cityId);
    }

    public Optional<Promotion> findById(long id) {
        return Jdbc.queryOne(SELECT + " WHERE p.id = ?", PromotionDao::map, id);
    }

    public long insert(Promotion p, long createdBy) {
        return Jdbc.insert("""
                INSERT INTO promotions (title, client_id, city_id, location, promo_date, status, coordinator_id,
                                        notes, required_promoters, allowance, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                p.title(), p.clientId(), p.cityId(), p.location(), p.date(), p.status(),
                p.coordinatorId(), p.notes(), p.requiredPromoters(), p.allowance(), createdBy);
    }

    /** Mijenja podatke promocije; ako se promijeni dnevnica, vazi za sve vec dodijeljene promotere. */
    public void update(Promotion p) {
        Jdbc.inTransaction(con -> {
            Jdbc.update(con, """
                    UPDATE promotions SET title = ?, client_id = ?, city_id = ?, location = ?, promo_date = ?,
                           coordinator_id = ?, notes = ?, required_promoters = ?, allowance = ?
                    WHERE id = ?""",
                    p.title(), p.clientId(), p.cityId(), p.location(), p.date(), p.coordinatorId(), p.notes(),
                    p.requiredPromoters(), p.allowance(), p.id());
            Jdbc.update(con, "UPDATE promotion_promoters SET allowance = ? WHERE promotion_id = ?",
                    p.allowance(), p.id());
        });
    }

    public void updateStatus(long id, PromotionStatus status) {
        Jdbc.update("UPDATE promotions SET status = ? WHERE id = ?", status, id);
    }

    public void delete(long id) {
        Jdbc.update("DELETE FROM promotions WHERE id = ?", id);
    }
}

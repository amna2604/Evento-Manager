package ba.evento.manager.dao;

import ba.evento.manager.model.Promoter;
import ba.evento.manager.util.Jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class PromoterDao {

    private static final String SELECT = """
            SELECT pr.id, pr.full_name, pr.phone, pr.city_id, pr.active, pr.photo, c.name AS city_name,
                   (SELECT COUNT(*) FROM promotion_promoters pp
                      JOIN promotions p ON p.id = pp.promotion_id
                     WHERE pp.promoter_id = pr.id AND p.status <> 'OTKAZANA'
                       AND p.promo_date BETWEEN ? AND ?) AS promo_count,
                   (SELECT COALESCE(SUM(pp.allowance), 0) FROM promotion_promoters pp
                      JOIN promotions p ON p.id = pp.promotion_id
                     WHERE pp.promoter_id = pr.id AND p.status = 'ZAVRSENA'
                       AND p.promo_date BETWEEN ? AND ?) AS allowance_sum
            FROM promoters pr JOIN cities c ON c.id = pr.city_id
            """;

    private static Promoter map(ResultSet rs) throws SQLException {
        return new Promoter(
                rs.getLong("id"),
                rs.getString("full_name"),
                rs.getString("phone"),
                rs.getLong("city_id"),
                rs.getString("city_name"),
                rs.getBoolean("active"),
                rs.getInt("promo_count"),
                rs.getBigDecimal("allowance_sum"),
                rs.getString("photo"));
    }

    public List<Promoter> findAll(Long cityId, LocalDate from, LocalDate to) {
        if (cityId == null) {
            return Jdbc.query(SELECT + " ORDER BY pr.full_name", PromoterDao::map, from, to, from, to);
        }
        return Jdbc.query(SELECT + " WHERE pr.city_id = ? ORDER BY pr.full_name", PromoterDao::map,
                from, to, from, to, cityId);
    }

    public List<Promoter> findActive() {
        LocalDate today = LocalDate.now();
        return Jdbc.query(SELECT + " WHERE pr.active = 1 ORDER BY pr.full_name", PromoterDao::map,
                today, today, today, today);
    }

    public long insert(String fullName, String phone, long cityId, String photo) {
        return Jdbc.insert("INSERT INTO promoters (full_name, phone, city_id, photo) VALUES (?, ?, ?, ?)",
                fullName, phone, cityId, photo);
    }

    public void update(long id, String fullName, String phone, long cityId, boolean active, String photo) {
        Jdbc.update("UPDATE promoters SET full_name = ?, phone = ?, city_id = ?, active = ?, photo = ? WHERE id = ?",
                fullName, phone, cityId, active, photo, id);
    }
}

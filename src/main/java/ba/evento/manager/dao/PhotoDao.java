package ba.evento.manager.dao;

import ba.evento.manager.model.Photo;
import ba.evento.manager.util.Jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.HashMap;
import java.util.Map;

public class PhotoDao {

    private static final String SELECT = """
            SELECT ph.id, ph.promotion_id, ph.file_name, ph.caption, ph.uploaded_at,
                   p.title, p.promo_date, p.location, ci.name AS city_name, u.full_name AS coordinator_name
            FROM photos ph
            JOIN promotions p ON p.id = ph.promotion_id
            JOIN cities ci ON ci.id = p.city_id
            LEFT JOIN users u ON u.id = p.coordinator_id
            """;

    private static Photo map(ResultSet rs) throws SQLException {
        return new Photo(
                rs.getLong("id"),
                rs.getLong("promotion_id"),
                rs.getString("title"),
                rs.getString("file_name"),
                rs.getString("caption"),
                Jdbc.date(rs, "promo_date"),
                rs.getString("city_name"),
                rs.getString("location"),
                rs.getString("coordinator_name"),
                Jdbc.dateTime(rs, "uploaded_at"));
    }

    public List<Photo> findByPromotion(long promotionId) {
        return Jdbc.query(SELECT + " WHERE ph.promotion_id = ? ORDER BY ph.uploaded_at, ph.id",
                PhotoDao::map, promotionId);
    }


    public List<Photo> findLatest(Long cityId, int limit) {
        if (cityId == null) {
            return Jdbc.query(SELECT + " ORDER BY ph.uploaded_at DESC, ph.id DESC LIMIT ?", PhotoDao::map, limit);
        }
        return Jdbc.query(SELECT + " WHERE p.city_id = ? ORDER BY ph.uploaded_at DESC, ph.id DESC LIMIT ?",
                PhotoDao::map, cityId, limit);
    }

    public Map<Long, Integer> countByPromotion() {
        Map<Long, Integer> counts = new HashMap<>();
        Jdbc.query("SELECT promotion_id, COUNT(*) AS n FROM photos GROUP BY promotion_id",
                rs -> counts.put(rs.getLong("promotion_id"), rs.getInt("n")));
        return counts;
    }


    public Optional<Photo> findById(long id) {
        return Jdbc.queryOne(SELECT + " WHERE ph.id = ?", PhotoDao::map, id);
    }

    public long insert(long promotionId, String fileName, String caption, long userId) {
        return Jdbc.insert("INSERT INTO photos (promotion_id, file_name, caption, uploaded_by) VALUES (?, ?, ?, ?)",
                promotionId, fileName, caption, userId);
    }

    public void delete(long id) {
        Jdbc.update("DELETE FROM photos WHERE id = ?", id);
    }
}

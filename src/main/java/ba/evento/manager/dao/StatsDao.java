package ba.evento.manager.dao;

import ba.evento.manager.model.DashboardStats;
import ba.evento.manager.model.MovementType;
import ba.evento.manager.model.PromotionStatus;
import ba.evento.manager.model.SalesGrouping;
import ba.evento.manager.util.Jdbc;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class StatsDao {

    public DashboardStats dashboard(Long cityId, LocalDate from, LocalDate to) {
        String city = cityId == null ? "" : " AND p.city_id = ?";
        Object[] args = cityId == null ? new Object[]{from, to} : new Object[]{from, to, cityId};

        int promotions = Jdbc.count("""
                SELECT COUNT(*) FROM promotions p
                WHERE p.status <> 'OTKAZANA' AND p.promo_date BETWEEN ? AND ?""" + city, args);
        int finished = Jdbc.count("""
                SELECT COUNT(*) FROM promotions p
                WHERE p.status = 'ZAVRSENA' AND p.promo_date BETWEEN ? AND ?""" + city, args);
        int promoters = Jdbc.count("""
                SELECT COUNT(DISTINCT pp.promoter_id) FROM promotion_promoters pp
                JOIN promotions p ON p.id = pp.promotion_id
                WHERE p.status <> 'OTKAZANA' AND p.promo_date BETWEEN ? AND ?""" + city, args);
        int freeGiven = Jdbc.count("""
                SELECT COALESCE(SUM(pp.free_given), 0) FROM promotion_products pp
                JOIN promotions p ON p.id = pp.promotion_id
                WHERE p.status <> 'OTKAZANA' AND p.promo_date BETWEEN ? AND ?""" + city, args);

        // realizacija plana: koliko je promocija iz mjeseca, ciji je datum vec prosao, zavrseno
        LocalDate upTo = to.isAfter(LocalDate.now()) ? LocalDate.now() : to;
        Object[] dueArgs = cityId == null ? new Object[]{from, upTo} : new Object[]{from, upTo, cityId};
        int due = Jdbc.count("""
                SELECT COUNT(*) FROM promotions p
                WHERE p.status <> 'OTKAZANA' AND p.promo_date BETWEEN ? AND ?""" + city, dueArgs);
        int percent = due == 0 ? 0 : Math.min(100, Math.round(100f * finished / due));
        return new DashboardStats(promotions, promoters, freeGiven, percent);
    }

    public List<List<Object>> monthlyPromotions(LocalDate from, LocalDate to, Long cityId) {
        String city = cityId == null ? "" : " AND p.city_id = ?";
        return Jdbc.query("""
                SELECT p.promo_date, p.title, cl.name AS client_name, ci.name AS city_name, p.location,
                       COALESCE(u.full_name, '-') AS coordinator, p.status,
                       (SELECT COUNT(*) FROM promotion_promoters pp WHERE pp.promotion_id = p.id) AS promoters
                FROM promotions p
                JOIN clients cl ON cl.id = p.client_id
                JOIN cities ci ON ci.id = p.city_id
                LEFT JOIN users u ON u.id = p.coordinator_id
                WHERE p.promo_date BETWEEN ? AND ?""" + city + " ORDER BY p.promo_date, p.id",
                rs -> List.<Object>of(
                        Jdbc.date(rs, "promo_date"),
                        rs.getString("title"),
                        rs.getString("client_name"),
                        rs.getString("city_name"),
                        nullToDash(rs.getString("location")),
                        rs.getString("coordinator"),
                        PromotionStatus.valueOf(rs.getString("status")).label(),
                        rs.getInt("promoters")),
                params(from, to, cityId, null));
    }

    public List<List<Object>> sales(LocalDate from, LocalDate to, Long cityId, Long clientId, SalesGrouping grouping) {
        String filters = (cityId == null ? "" : " AND pr.city_id = ?") + (clientId == null ? "" : " AND pr.client_id = ?");
        return Jdbc.query("SELECT " + grouping.sqlExpression() + " AS grp, "
                        + "SUM(pp.sent_qty) AS sent, SUM(pp.sold_qty) AS sold, SUM(pp.free_sent) AS free_sent, "
                        + "SUM(pp.free_given) AS free_given, SUM(pp.remaining_qty) AS remaining "
                        + """
                        FROM promotion_products pp
                        JOIN promotions pr ON pr.id = pp.promotion_id
                        JOIN products p ON p.id = pp.product_id
                        JOIN cities ci ON ci.id = pr.city_id
                        JOIN clients cl ON cl.id = pr.client_id
                        WHERE pr.status <> 'OTKAZANA' AND pr.promo_date BETWEEN ? AND ?"""
                        + filters + " GROUP BY grp ORDER BY grp",
                rs -> List.<Object>of(
                        rs.getString("grp"),
                        rs.getInt("sent"),
                        rs.getInt("sold"),
                        rs.getInt("free_sent"),
                        rs.getInt("free_given"),
                        rs.getInt("remaining")),
                params(from, to, cityId, clientId));
    }

    public List<List<Object>> equipmentMovements(LocalDate from, LocalDate to, Long cityId) {
        String city = cityId == null ? "" : " AND m.city_id = ?";
        return Jdbc.query("""
                SELECT m.moved_on, e.name AS equipment_name, ci.name AS city_name, p.title AS promotion_title,
                       m.movement_type, m.qty, m.note
                FROM equipment_movements m
                JOIN equipment e ON e.id = m.equipment_id
                JOIN cities ci ON ci.id = m.city_id
                LEFT JOIN promotions p ON p.id = m.promotion_id
                WHERE m.moved_on BETWEEN ? AND ?""" + city + " ORDER BY m.moved_on, m.id",
                rs -> List.<Object>of(
                        Jdbc.date(rs, "moved_on"),
                        rs.getString("equipment_name"),
                        rs.getString("city_name"),
                        nullToDash(rs.getString("promotion_title")),
                        MovementType.valueOf(rs.getString("movement_type")).label(),
                        rs.getInt("qty"),
                        nullToDash(rs.getString("note"))),
                params(from, to, cityId, null));
    }

    /** Dnevnice se obracunavaju samo za zavrsene promocije. */
    public List<List<Object>> allowances(LocalDate from, LocalDate to, Long cityId) {
        String city = cityId == null ? "" : " AND p.city_id = ?";
        return Jdbc.query("""
                SELECT p.promo_date, ci.name AS city_name, p.location, p.title, pr.full_name, pp.allowance
                FROM promotion_promoters pp
                JOIN promotions p ON p.id = pp.promotion_id
                JOIN promoters pr ON pr.id = pp.promoter_id
                JOIN cities ci ON ci.id = p.city_id
                WHERE p.status = 'ZAVRSENA' AND p.promo_date BETWEEN ? AND ?""" + city
                        + " ORDER BY ci.name, p.promo_date, pr.full_name",
                rs -> List.<Object>of(
                        Jdbc.date(rs, "promo_date"),
                        rs.getString("city_name"),
                        locationText(rs.getString("title"), rs.getString("location")),
                        rs.getString("full_name"),
                        rs.getBigDecimal("allowance")),
                params(from, to, cityId, null));
    }

    public List<List<Object>> completedByClient(LocalDate from, LocalDate to, Long cityId, Long clientId) {
        String filters = (cityId == null ? "" : " AND p.city_id = ?") + (clientId == null ? "" : " AND p.client_id = ?");
        return Jdbc.query("""
                SELECT cl.name AS client_name, p.title, p.promo_date, ci.name AS city_name,
                       COALESCE(SUM(pp.sold_qty), 0) AS sold, COALESCE(SUM(pp.free_given), 0) AS free_given
                FROM promotions p
                JOIN clients cl ON cl.id = p.client_id
                JOIN cities ci ON ci.id = p.city_id
                LEFT JOIN promotion_products pp ON pp.promotion_id = p.id
                WHERE p.status = 'ZAVRSENA' AND p.promo_date BETWEEN ? AND ?""" + filters + """
                 GROUP BY p.id, cl.name, p.title, p.promo_date, ci.name
                 ORDER BY cl.name, p.promo_date""",
                rs -> List.<Object>of(
                        rs.getString("client_name"),
                        rs.getString("title"),
                        Jdbc.date(rs, "promo_date"),
                        rs.getString("city_name"),
                        rs.getInt("sold"),
                        rs.getInt("free_given")),
                params(from, to, cityId, clientId));
    }

    private static Object[] params(LocalDate from, LocalDate to, Long cityId, Long clientId) {
        List<Object> list = new ArrayList<>(List.of(from, to));
        if (cityId != null) {
            list.add(cityId);
        }
        if (clientId != null) {
            list.add(clientId);
        }
        return list.toArray();
    }

    private static String nullToDash(String text) {
        return text == null || text.isBlank() ? "-" : text;
    }

    private static String locationText(String title, String location) {
        return location == null || location.isBlank() ? title : location;
    }
}

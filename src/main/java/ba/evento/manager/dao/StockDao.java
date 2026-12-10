package ba.evento.manager.dao;

import ba.evento.manager.model.ProductStock;
import ba.evento.manager.model.StockChange;
import ba.evento.manager.util.Jdbc;

import java.util.List;
public class StockDao {

    public List<ProductStock> findProducts() {
        return Jdbc.query("""
                SELECT p.id, p.name, p.stock_qty, c.name AS client_name
                FROM products p LEFT JOIN clients c ON c.id = p.client_id
                ORDER BY p.name""",
                rs -> new ProductStock(
                        rs.getLong("id"),
                        rs.getString("name"),
                        rs.getString("client_name"),
                        rs.getInt("stock_qty")));
    }

    public List<StockChange> findChanges(long productId) {
        return Jdbc.query("""
                SELECT s.id, s.product_id, s.delta, s.reason, s.changed_at, u.full_name
                FROM stock_changes s LEFT JOIN users u ON u.id = s.user_id
                WHERE s.product_id = ? ORDER BY s.changed_at DESC, s.id DESC""",
                rs -> new StockChange(
                        rs.getLong("id"),
                        rs.getLong("product_id"),
                        rs.getInt("delta"),
                        rs.getString("reason"),
                        rs.getString("full_name"),
                        rs.getTimestamp("changed_at").toLocalDateTime()),
                productId);
    }
    public void adjustStock(long productId, int delta, String reason, long userId) {
        Jdbc.update("UPDATE products SET stock_qty = stock_qty + ? WHERE id = ?", delta, productId);
        Jdbc.update("INSERT INTO stock_changes (product_id, delta, reason, user_id) VALUES (?, ?, ?, ?)",
                productId, delta, reason, userId);
    }
}

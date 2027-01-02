package ba.evento.manager.dao;

import ba.evento.manager.model.Product;
import ba.evento.manager.model.StockChange;
import ba.evento.manager.util.Jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class ProductDao {

    private static final String SELECT = """
            SELECT p.id, p.name, p.client_id, p.stock_qty, c.name AS client_name
            FROM products p LEFT JOIN clients c ON c.id = p.client_id
            """;

    private static Product map(ResultSet rs) throws SQLException {
        return new Product(
                rs.getLong("id"),
                rs.getString("name"),
                Jdbc.nullableLong(rs, "client_id"),
                rs.getString("client_name"),
                rs.getInt("stock_qty"));
    }

    public List<Product> findAll() {
        return Jdbc.query(SELECT + " ORDER BY p.name", ProductDao::map);
    }

    public Optional<Product> findById(long id) {
        return Jdbc.queryOne(SELECT + " WHERE p.id = ?", ProductDao::map, id);
    }

    public long insert(String name, Long clientId, int stockQty) {
        return Jdbc.insert("INSERT INTO products (name, client_id, stock_qty) VALUES (?, ?, ?)",
                name, clientId, stockQty);
    }

    public void update(long id, String name, Long clientId) {
        Jdbc.update("UPDATE products SET name = ?, client_id = ? WHERE id = ?", name, clientId, id);
    }

    public void delete(long id) {
        Jdbc.update("DELETE FROM products WHERE id = ?", id);
    }

    public void adjustStock(long productId, int delta, String reason, long userId) {
        Jdbc.inTransaction(con -> {
            Jdbc.update(con, "UPDATE products SET stock_qty = stock_qty + ? WHERE id = ?", delta, productId);
            Jdbc.update(con, "INSERT INTO stock_changes (product_id, delta, reason, user_id) VALUES (?, ?, ?, ?)",
                    productId, delta, reason, userId);
        });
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
                        Jdbc.dateTime(rs, "changed_at")),
                productId);
    }
}

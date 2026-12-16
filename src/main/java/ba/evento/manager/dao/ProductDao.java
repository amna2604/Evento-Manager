package ba.evento.manager.dao;

import ba.evento.manager.model.Product;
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
}
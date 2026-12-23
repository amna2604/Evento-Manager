package ba.evento.manager.service;

import ba.evento.manager.util.AppPaths;
import ba.evento.manager.util.DataAccessException;
import ba.evento.manager.util.Database;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Backup baze u obliku SQL skripte s INSERT naredbama. Radi bez mysqldump alata,
 * pa funkcionise na svakom racunaru na kojem radi i aplikacija.
 */
public class BackupService {

    /** Redoslijed je bitan zbog stranih kljuceva. */
    private static final List<String> TABLES = List.of(
            "cities", "users", "clients", "promoters", "products", "stock_changes", "equipment",
            "promotions", "promotion_products", "promotion_promoters", "equipment_movements",
            "reports", "photos");

    public Path backupToDefaultFolder() {
        String stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(LocalDateTime.now());
        Path target = AppPaths.backupDir().resolve("evento-backup-" + stamp + ".sql");
        backupTo(target);
        return target;
    }

    public void backupTo(Path target) {
        try (Connection con = Database.getConnection();
             BufferedWriter out = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            out.write("-- Evento Manager backup, " + LocalDateTime.now() + "\n");
            out.write("-- Vraćanje: prvo pokrenuti schema.sql na praznoj bazi, zatim ovu skriptu.\n");
            out.write("SET FOREIGN_KEY_CHECKS = 0;\n\n");
            for (String table : TABLES) {
                dumpTable(con, table, out);
            }
            out.write("SET FOREIGN_KEY_CHECKS = 1;\n");
        } catch (SQLException | IOException e) {
            throw new DataAccessException("Backup nije uspio", e);
        }
    }

    private void dumpTable(Connection con, String table, BufferedWriter out) throws SQLException, IOException {
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM " + table)) {
            ResultSetMetaData meta = rs.getMetaData();
            int columns = meta.getColumnCount();
            StringBuilder names = new StringBuilder();
            for (int i = 1; i <= columns; i++) {
                names.append(i > 1 ? ", " : "").append(meta.getColumnName(i));
            }
            while (rs.next()) {
                StringBuilder values = new StringBuilder();
                for (int i = 1; i <= columns; i++) {
                    values.append(i > 1 ? ", " : "").append(literal(rs, meta, i));
                }
                out.write("INSERT INTO " + table + " (" + names + ") VALUES (" + values + ");\n");
            }
            out.write("\n");
        }
    }

    static String literal(ResultSet rs, ResultSetMetaData meta, int index) throws SQLException {
        String value = rs.getString(index);
        if (value == null) {
            return "NULL";
        }
        return switch (meta.getColumnType(index)) {
            case Types.INTEGER, Types.BIGINT, Types.SMALLINT, Types.TINYINT, Types.DECIMAL, Types.NUMERIC,
                 Types.DOUBLE, Types.FLOAT -> value;
            case Types.BIT, Types.BOOLEAN -> value.equals("true") || value.equals("1") ? "1" : "0";
            default -> quote(value);
        };
    }

    static String quote(String value) {
        return "'" + value.replace("\\", "\\\\").replace("'", "''") + "'";
    }
}
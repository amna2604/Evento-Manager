package ba.evento.manager.dao;

import ba.evento.manager.model.PromotionProduct;
import ba.evento.manager.util.Jdbc;

import java.util.List;

public class PromotionProductDao {

    public List<PromotionProduct> findByPromotion(long promotionId) {
        return Jdbc.query("""
                SELECT pp.id, pp.promotion_id, pp.product_id, pp.sent_qty, pp.sold_qty, pp.free_sent,
                       pp.free_given, pp.remaining_qty, p.name
                FROM promotion_products pp JOIN products p ON p.id = pp.product_id
                WHERE pp.promotion_id = ? ORDER BY p.name""",
                rs -> new PromotionProduct(
                        rs.getLong("id"),
                        rs.getLong("promotion_id"),
                        rs.getLong("product_id"),
                        rs.getString("name"),
                        rs.getInt("sent_qty"),
                        rs.getInt("sold_qty"),
                        rs.getInt("free_sent"),
                        rs.getInt("free_given"),
                        rs.getInt("remaining_qty")),
                promotionId);
    }

    public long add(long promotionId, long productId) {
        return Jdbc.insert("INSERT INTO promotion_products (promotion_id, product_id) VALUES (?, ?)",
                promotionId, productId);
    }

    public void update(PromotionProduct pp) {
        Jdbc.update("""
                UPDATE promotion_products
                SET sent_qty = ?, sold_qty = ?, free_sent = ?, free_given = ?, remaining_qty = ?
                WHERE id = ?""",
                pp.sentQty(), pp.soldQty(), pp.freeSent(), pp.freeGiven(), pp.remainingQty(), pp.id());
    }

    public void delete(long id) {
        Jdbc.update("DELETE FROM promotion_products WHERE id = ?", id);
    }
}
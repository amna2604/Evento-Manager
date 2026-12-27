package ba.evento.manager.dao;

import ba.evento.manager.model.PromotionPromoter;
import ba.evento.manager.util.Jdbc;

import java.math.BigDecimal;
import java.util.List;

public class PromotionPromoterDao {

    public List<PromotionPromoter> findByPromotion(long promotionId) {
        return Jdbc.query("""
                SELECT pp.promotion_id, pp.promoter_id, pp.allowance, pr.full_name, pr.phone
                FROM promotion_promoters pp JOIN promoters pr ON pr.id = pp.promoter_id
                WHERE pp.promotion_id = ? ORDER BY pr.full_name""",
                rs -> new PromotionPromoter(
                        rs.getLong("promotion_id"),
                        rs.getLong("promoter_id"),
                        rs.getString("full_name"),
                        rs.getString("phone"),
                        rs.getBigDecimal("allowance")),
                promotionId);
    }

    public void add(long promotionId, long promoterId, BigDecimal allowance) {
        Jdbc.update("INSERT INTO promotion_promoters (promotion_id, promoter_id, allowance) VALUES (?, ?, ?)",
                promotionId, promoterId, allowance);
    }

    public void updateAllowance(long promotionId, long promoterId, BigDecimal allowance) {
        Jdbc.update("UPDATE promotion_promoters SET allowance = ? WHERE promotion_id = ? AND promoter_id = ?",
                allowance, promotionId, promoterId);
    }

    public void remove(long promotionId, long promoterId) {
        Jdbc.update("DELETE FROM promotion_promoters WHERE promotion_id = ? AND promoter_id = ?",
                promotionId, promoterId);
    }
}

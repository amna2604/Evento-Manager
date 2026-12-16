package ba.evento.manager.model;

import java.math.BigDecimal;

public record PromotionPromoter(
        long promotionId,
        long promoterId,
        String promoterName,
        String phone,
        BigDecimal allowance) {
}

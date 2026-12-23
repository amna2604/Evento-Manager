package ba.evento.manager.model;

/** Kolicine jednog proizvoda na jednoj promociji. */
public record PromotionProduct(
        long id,
        long promotionId,
        long productId,
        String productName,
        int sentQty,
        int soldQty,
        int freeSent,
        int freeGiven,
        int remainingQty) {

    public PromotionProduct withQuantities(int sent, int sold, int freeSent, int freeGiven, int remaining) {
        return new PromotionProduct(id, promotionId, productId, productName, sent, sold, freeSent, freeGiven, remaining);
    }
}
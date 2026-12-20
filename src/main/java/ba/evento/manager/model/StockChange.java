package ba.evento.manager.model;

import java.time.LocalDateTime;

public record StockChange(long id, long productId, int delta, String reason, String userName, LocalDateTime changedAt) {
}

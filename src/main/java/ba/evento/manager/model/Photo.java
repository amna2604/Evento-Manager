package ba.evento.manager.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record Photo(
        long id,
        long promotionId,
        String promotionTitle,
        String fileName,
        String caption,
        LocalDate promotionDate,
        String cityName,
        String location,
        String coordinatorName,
        LocalDateTime uploadedAt) {
}

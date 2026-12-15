package ba.evento.manager.model;

import java.time.LocalDateTime;

/** Zavrsni izvjestaj koordinatora za jednu promociju. */
public record Report(
        long id,
        long promotionId,
        Long authorId,
        String summary,
        ReportStatus status,
        LocalDateTime submittedAt,
        LocalDateTime reviewedAt,
        String reviewerName,
        String managerComment) {
}

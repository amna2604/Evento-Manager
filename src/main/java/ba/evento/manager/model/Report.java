package ba.evento.manager.model;

import java.time.LocalDateTime;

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
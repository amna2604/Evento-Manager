package ba.evento.manager.dao;

import ba.evento.manager.model.PromotionStatus;
import ba.evento.manager.model.Report;
import ba.evento.manager.model.ReportStatus;
import ba.evento.manager.util.Jdbc;

import java.time.LocalDateTime;
import java.util.Optional;

public class ReportDao {

    public Optional<Report> findByPromotion(long promotionId) {
        return Jdbc.queryOne("""
                SELECT r.id, r.promotion_id, r.author_id, r.summary, r.status, r.submitted_at,
                       r.reviewed_at, r.manager_comment, u.full_name AS reviewer_name
                FROM reports r LEFT JOIN users u ON u.id = r.reviewer_id
                WHERE r.promotion_id = ?""",
                rs -> new Report(
                        rs.getLong("id"),
                        rs.getLong("promotion_id"),
                        Jdbc.nullableLong(rs, "author_id"),
                        rs.getString("summary"),
                        ReportStatus.valueOf(rs.getString("status")),
                        Jdbc.dateTime(rs, "submitted_at"),
                        Jdbc.dateTime(rs, "reviewed_at"),
                        rs.getString("reviewer_name"),
                        rs.getString("manager_comment")),
                promotionId);
    }

    public void saveSummary(long promotionId, long authorId, String summary) {
        int updated = Jdbc.update("UPDATE reports SET summary = ?, author_id = ? WHERE promotion_id = ?",
                summary, authorId, promotionId);
        if (updated == 0) {
            Jdbc.insert("INSERT INTO reports (promotion_id, author_id, summary, status) VALUES (?, ?, ?, ?)",
                    promotionId, authorId, summary, ReportStatus.NACRT);
        }
    }

    public void submit(long promotionId) {
        Jdbc.update("UPDATE reports SET status = ?, submitted_at = ?, manager_comment = NULL WHERE promotion_id = ?",
                ReportStatus.PREDAN, LocalDateTime.now(), promotionId);
    }

    /**
     * Menadzer odobrava ili vraca izvjestaj. Odobren izvjestaj znaci da je promocija zavrsena,
     * pa se oba podatka mijenjaju zajedno u jednoj transakciji.
     */
    public void review(long promotionId, ReportStatus decision, long reviewerId, String comment) {
        Jdbc.inTransaction(con -> {
            Jdbc.update(con, """
                    UPDATE reports SET status = ?, reviewed_at = ?, reviewer_id = ?, manager_comment = ?
                    WHERE promotion_id = ?""",
                    decision, LocalDateTime.now(), reviewerId, comment, promotionId);
            if (decision == ReportStatus.ODOBREN) {
                Jdbc.update(con, "UPDATE promotions SET status = ? WHERE id = ?",
                        PromotionStatus.ZAVRSENA, promotionId);
            }
        });
    }
}

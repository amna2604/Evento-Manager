package ba.evento.manager.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportStatusTest {

    @Test
    void onlySubmittedReportCanBeReviewed() {
        assertTrue(ReportStatus.PREDAN.canBeReviewed());
        assertFalse(ReportStatus.NACRT.canBeReviewed());
        assertFalse(ReportStatus.VRACEN.canBeReviewed());
        assertFalse(ReportStatus.ODOBREN.canBeReviewed());
    }

    @Test
    void draftAndReturnedReportsAreEditable() {
        assertTrue(ReportStatus.NACRT.isEditable());
        assertTrue(ReportStatus.VRACEN.isEditable());
        assertFalse(ReportStatus.PREDAN.isEditable());
        assertFalse(ReportStatus.ODOBREN.isEditable());
    }
}
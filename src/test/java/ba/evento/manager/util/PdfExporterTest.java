package ba.evento.manager.util;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfExporterTest {

    private static TabularReport sample(int rows) {
        List<List<Object>> data = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            data.add(List.of(LocalDate.of(2026, 12, 1 + i % 28), "Šampon čokolada ćevapi đak žaba " + i,
                    "Zenica", 10));
        }
        data.add(List.of("Ukupno", "", "", 10 * rows));
        return new TabularReport("Prodaja i podijeljeni gratisi", "Zenica | Decembar 2026",
                List.of("Datum", "Proizvod", "Grad", "Prodano"), data, Set.of(3), true,
                List.of("Napomena ispod tabele."), List.of());
    }

    @Test
    void pdfIsCreatedAndContainsBosnianLetters(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("izvjestaj.pdf");
        PdfExporter.export(sample(5), "Amna Bećak", file);

        try (PDDocument doc = Loader.loadPDF(file.toFile())) {
            assertEquals(1, doc.getNumberOfPages());
            String text = new PDFTextStripper().getText(doc);
            assertTrue(text.contains("Prodaja i podijeljeni gratisi"));
            assertTrue(text.contains("čokolada ćevapi đak"));
            assertTrue(text.contains("Stranica 1 / 1"));
        }
    }

    @Test
    void longReportSpansMultiplePages(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("dugacak.pdf");
        PdfExporter.export(sample(120), "Test", file);
        try (PDDocument doc = Loader.loadPDF(file.toFile())) {
            assertTrue(doc.getNumberOfPages() > 1);
        }
    }

    @Test
    void cellsAreFormattedForReading() {
        assertEquals("05/12/2026", TabularReport.text(LocalDate.of(2026, 12, 5)));
        assertEquals("1.250,50", TabularReport.text(new BigDecimal("1250.5")));
        assertEquals("", TabularReport.text(null));
        assertEquals("Decembar 2026", TabularReport.month(YearMonth.of(2026, 12)));
    }
}

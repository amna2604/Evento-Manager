package ba.evento.manager.util;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExportersTest {

    private static TabularReport sample(int rows) {
        List<List<Object>> data = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            data.add(List.of(LocalDate.of(2026, 3, 1 + i % 28), "Šetnja čokolada ćevapi đak žaba " + i,
                    "Zenica", new BigDecimal("40.00")));
        }
        data.add(List.of("Ukupno", "", "", new BigDecimal(40 * rows)));
        return new TabularReport("Obračun dnevnica", "Zenica | Mart 2026",
                List.of("Datum", "Promotor", "Grad", "Dnevnica (KM)"), data, Set.of(3), true,
                List.of("Uključene su samo završene promocije."), -1);
    }

    @Test
    void pdfIsCreatedAndContainsBosnianLetters(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("izvjestaj.pdf");
        PdfExporter.export(sample(5), "Amna Bećak", file);

        try (PDDocument doc = Loader.loadPDF(file.toFile())) {
            assertEquals(1, doc.getNumberOfPages());
            String text = new PDFTextStripper().getText(doc);
            assertTrue(text.contains("Obračun dnevnica"));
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
    void excelHasHeaderRowsAndNumericCells(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("izvjestaj.xlsx");
        ExcelExporter.export(sample(3), file);

        try (InputStream in = Files.newInputStream(file); Workbook wb = new XSSFWorkbook(in)) {
            Sheet sheet = wb.getSheetAt(0);
            // red 0 naslov, 1 podnaslov, 2 prazan, 3 zaglavlje, 4.. podaci
            assertEquals("Datum", sheet.getRow(3).getCell(0).getStringCellValue());
            assertEquals(40.0, sheet.getRow(4).getCell(3).getNumericCellValue(), 0.001);
            assertEquals("Ukupno", sheet.getRow(7).getCell(0).getStringCellValue());
            assertEquals(120.0, sheet.getRow(7).getCell(3).getNumericCellValue(), 0.001);
        }
    }

    @Test
    void sheetNameIsSanitized() {
        assertEquals("Prodaja i gratisi", ExcelExporter.sheetName("Prodaja i gratisi"));
        assertTrue(ExcelExporter.sheetName("a/b?c*d[e]:f" + "x".repeat(40)).length() <= 31);
    }
}

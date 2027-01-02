package ba.evento.manager.util;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class PdfExporter {

    private static final float MARGIN = 36f;
    private static final float FONT_SIZE = 8.5f;
    private static final float LEADING = 11f;
    private static final float PADDING = 4f;
    private static final float MIN_COLUMN = 38f;
    private static final float MAX_COLUMN = 230f;

    private PdfExporter() {
    }

    public static void export(TabularReport report, String author, Path target) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            PDFont regular = loadFont(doc, "/fonts/DejaVuSans.ttf");
            PDFont bold = loadFont(doc, "/fonts/DejaVuSans-Bold.ttf");

            boolean landscape = report.headers().size() > 6;
            PDRectangle size = landscape
                    ? new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth())
                    : PDRectangle.A4;

            Renderer renderer = new Renderer(doc, regular, bold, size, report);
            renderer.render();
            renderer.addFooters(author);

            doc.save(target.toFile());
        }
    }

    private static PDFont loadFont(PDDocument doc, String resource) throws IOException {
        try (InputStream in = PdfExporter.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IOException("Nedostaje font " + resource);
            }
            return PDType0Font.load(doc, in);
        }
    }

    private static final class Renderer {
        private final PDDocument doc;
        private final PDFont regular;
        private final PDFont bold;
        private final PDRectangle size;
        private final TabularReport report;
        private final List<PDPage> pages = new ArrayList<>();
        private final float[] widths;
        private PDPageContentStream out;
        private float y;

        Renderer(PDDocument doc, PDFont regular, PDFont bold, PDRectangle size, TabularReport report) {
            this.doc = doc;
            this.regular = regular;
            this.bold = bold;
            this.size = size;
            this.report = report;
            this.widths = columnWidths();
        }

        void render() throws IOException {
            newPage(true);
            drawTableHeader();
            List<List<Object>> rows = report.rows();
            for (int i = 0; i < rows.size(); i++) {
                boolean totals = report.hasTotalsRow() && i == rows.size() - 1;
                drawRow(rows.get(i), i, totals);
            }
            drawNotes();
            out.close();
        }

        private void newPage(boolean first) throws IOException {
            if (out != null) {
                out.close();
            }
            PDPage page = new PDPage(size);
            doc.addPage(page);
            pages.add(page);
            out = new PDPageContentStream(doc, page);
            y = size.getHeight() - MARGIN;

            // naziv aplikacije i linija
            text("EVENTO MANAGER", bold, 9, MARGIN, y - 9, 15, 42, 71);
            float lineY = y - 16;
            rule(MARGIN, size.getWidth() - MARGIN, lineY, 1.2f, 31, 111, 229);
            y = lineY - 22;

            if (first) {
                text(clean(bold, report.title()), bold, 15, MARGIN, y, 15, 42, 71);
                y -= 17;
                if (report.subtitle() != null && !report.subtitle().isBlank()) {
                    text(clean(regular, report.subtitle()), regular, 9.5f, MARGIN, y, 90, 104, 125);
                    y -= 10;
                }
                y -= 12;
            } else {
                text(clean(regular, report.title()) + " (nastavak)", regular, 9, MARGIN, y, 90, 104, 125);
                y -= 18;
            }
        }

        private void ensureSpace(float needed) throws IOException {
            if (y - needed < MARGIN + 24) {
                newPage(false);
                drawTableHeader();
            }
        }

        private void drawTableHeader() throws IOException {
            List<List<String>> cells = new ArrayList<>();
            int lines = 1;
            for (int c = 0; c < report.headers().size(); c++) {
                List<String> wrapped = wrap(report.headers().get(c), bold, widths[c] - 2 * PADDING);
                cells.add(wrapped);
                lines = Math.max(lines, wrapped.size());
            }
            float height = lines * LEADING + 2 * PADDING;
            fill(MARGIN, y - height, tableWidth(), height, 15, 42, 71);
            float x = MARGIN;
            for (int c = 0; c < cells.size(); c++) {
                drawCell(cells.get(c), bold, x, y, widths[c], c, 255, 255, 255);
                x += widths[c];
            }
            y -= height;
        }

        private void drawRow(List<Object> row, int index, boolean totals) throws IOException {
            PDFont font = totals ? bold : regular;
            List<List<String>> cells = new ArrayList<>();
            int lines = 1;
            for (int c = 0; c < widths.length; c++) {
                String value = c < row.size() ? TabularReport.text(row.get(c)) : "";
                List<String> wrapped = wrap(value, font, widths[c] - 2 * PADDING);
                cells.add(wrapped);
                lines = Math.max(lines, wrapped.size());
            }
            float height = lines * LEADING + 2 * PADDING;
            ensureSpace(height);

            if (totals) {
                fill(MARGIN, y - height, tableWidth(), height, 228, 236, 248);
                rule(MARGIN, MARGIN + tableWidth(), y, 1f, 15, 42, 71);
            } else if (index % 2 == 1) {
                fill(MARGIN, y - height, tableWidth(), height, 244, 247, 251);
            }
            float x = MARGIN;
            for (int c = 0; c < cells.size(); c++) {
                drawCell(cells.get(c), font, x, y, widths[c], c, 27, 42, 60);
                x += widths[c];
            }
            y -= height;
            rule(MARGIN, MARGIN + tableWidth(), y, 0.4f, 221, 227, 236);
        }

        private void drawCell(List<String> lines, PDFont font, float x, float top, float width, int column,
                              int r, int g, int b) throws IOException {
            boolean right = report.numericColumns().contains(column);
            float lineY = top - PADDING - FONT_SIZE;
            for (String line : lines) {
                float textX = right ? x + width - PADDING - textWidth(font, line, FONT_SIZE) : x + PADDING;
                text(line, font, FONT_SIZE, textX, lineY, r, g, b);
                lineY -= LEADING;
            }
        }

        private void drawNotes() throws IOException {
            if (report.notes().isEmpty()) {
                return;
            }
            y -= 14;
            for (String note : report.notes()) {
                for (String line : wrap(note, regular, tableWidth())) {
                    ensureSpace(LEADING + 4);
                    text(line, regular, 8.5f, MARGIN, y - 8, 90, 104, 125);
                    y -= LEADING;
                }
                y -= 3;
            }
        }

        void addFooters(String author) throws IOException {
            String stamp = TabularReport.dateTime(LocalDateTime.now());
            String left = clean(regular, "Generisao: " + (author == null ? "-" : author) + " | " + stamp);
            for (int i = 0; i < pages.size(); i++) {
                try (PDPageContentStream cs = new PDPageContentStream(doc, pages.get(i),
                        PDPageContentStream.AppendMode.APPEND, true, true)) {
                    float footerY = MARGIN - 8;
                    cs.setStrokingColor(221 / 255f, 227 / 255f, 236 / 255f);
                    cs.setLineWidth(0.5f);
                    cs.moveTo(MARGIN, footerY + 12);
                    cs.lineTo(size.getWidth() - MARGIN, footerY + 12);
                    cs.stroke();

                    String right = "Stranica " + (i + 1) + " / " + pages.size();
                    cs.setNonStrokingColor(90 / 255f, 104 / 255f, 125 / 255f);
                    cs.beginText();
                    cs.setFont(regular, 8);
                    cs.newLineAtOffset(MARGIN, footerY);
                    cs.showText(left);
                    cs.endText();
                    cs.beginText();
                    cs.setFont(regular, 8);
                    cs.newLineAtOffset(size.getWidth() - MARGIN - textWidth(regular, right, 8), footerY);
                    cs.showText(right);
                    cs.endText();
                }
            }
        }

        // --- pomocne metode za crtanje ---

        private void text(String value, PDFont font, float fontSize, float x, float baseline,
                          int r, int g, int b) throws IOException {
            out.setNonStrokingColor(r / 255f, g / 255f, b / 255f);
            out.beginText();
            out.setFont(font, fontSize);
            out.newLineAtOffset(x, baseline);
            out.showText(value);
            out.endText();
        }

        private void fill(float x, float bottom, float width, float height, int r, int g, int b) throws IOException {
            out.setNonStrokingColor(r / 255f, g / 255f, b / 255f);
            out.addRect(x, bottom, width, height);
            out.fill();
        }

        private void rule(float x1, float x2, float yPos, float lineWidth, int r, int g, int b) throws IOException {
            out.setStrokingColor(r / 255f, g / 255f, b / 255f);
            out.setLineWidth(lineWidth);
            out.moveTo(x1, yPos);
            out.lineTo(x2, yPos);
            out.stroke();
        }

        private float tableWidth() {
            return size.getWidth() - 2 * MARGIN;
        }

        /** Sirine kolona prema duzini sadrzaja, svedene na raspolozivu sirinu stranice. */
        private float[] columnWidths() {
            int n = report.headers().size();
            float[] natural = new float[n];
            for (int c = 0; c < n; c++) {
                float max = textWidth(bold, clean(bold, report.headers().get(c)), FONT_SIZE);
                for (List<Object> row : report.rows()) {
                    if (c < row.size()) {
                        max = Math.max(max, textWidth(bold, clean(bold, TabularReport.text(row.get(c))), FONT_SIZE));
                    }
                }
                natural[c] = Math.min(MAX_COLUMN, Math.max(MIN_COLUMN, max + 2 * PADDING + 2));
            }
            float sum = 0;
            for (float w : natural) {
                sum += w;
            }
            float scale = tableWidth() / sum;
            float[] result = new float[n];
            for (int c = 0; c < n; c++) {
                result[c] = natural[c] * scale;
            }
            return result;
        }

        private List<String> wrap(String value, PDFont font, float maxWidth) {
            List<String> lines = new ArrayList<>();
            for (String paragraph : clean(font, value).split("\n", -1)) {
                StringBuilder line = new StringBuilder();
                for (String word : paragraph.split(" ")) {
                    for (String piece : breakLongWord(word, font, maxWidth)) {
                        String candidate = line.isEmpty() ? piece : line + " " + piece;
                        if (textWidth(font, candidate, FONT_SIZE) <= maxWidth || line.isEmpty()) {
                            line.setLength(0);
                            line.append(candidate);
                        } else {
                            lines.add(line.toString());
                            line.setLength(0);
                            line.append(piece);
                        }
                    }
                }
                lines.add(line.toString());
            }
            return lines;
        }

        private List<String> breakLongWord(String word, PDFont font, float maxWidth) {
            List<String> pieces = new ArrayList<>();
            StringBuilder current = new StringBuilder();
            for (char ch : word.toCharArray()) {
                if (textWidth(font, current.toString() + ch, FONT_SIZE) > maxWidth && !current.isEmpty()) {
                    pieces.add(current.toString());
                    current.setLength(0);
                }
                current.append(ch);
            }
            pieces.add(current.toString());
            return pieces;
        }
    }

    private static float textWidth(PDFont font, String text, float fontSize) {
        try {
            return font.getStringWidth(text) / 1000f * fontSize;
        } catch (IOException | IllegalArgumentException e) {
            return text.length() * fontSize * 0.55f;
        }
    }

    private static String clean(PDFont font, String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length());
        for (char ch : text.replace("\r", "").replace("\t", " ").toCharArray()) {
            if (ch == '\n') {
                sb.append(ch);
                continue;
            }
            try {
                font.getStringWidth(String.valueOf(ch));
                sb.append(ch);
            } catch (IOException | IllegalArgumentException e) {
                sb.append('?');
            }
        }
        return sb.toString();
    }
}

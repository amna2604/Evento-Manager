package ba.evento.manager.util;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public final class ExcelExporter {

    private ExcelExporter() {
    }

    public static void export(TabularReport report, Path target) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); OutputStream out = Files.newOutputStream(target)) {
            Sheet sheet = workbook.createSheet(sheetName(report.title()));
            CreationHelper helper = workbook.getCreationHelper();

            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setFont(titleFont);

            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            Font boldFont = workbook.createFont();
            boldFont.setBold(true);

            CellStyle dateStyle = workbook.createCellStyle();
            dateStyle.setDataFormat(helper.createDataFormat().getFormat("dd.mm.yyyy."));
            CellStyle moneyStyle = workbook.createCellStyle();
            moneyStyle.setDataFormat(helper.createDataFormat().getFormat("#,##0.00"));
            CellStyle intStyle = workbook.createCellStyle();
            intStyle.setDataFormat(helper.createDataFormat().getFormat("0"));
            intStyle.setAlignment(HorizontalAlignment.RIGHT);

            int rowIndex = 0;
            Cell titleCell = sheet.createRow(rowIndex++).createCell(0);
            titleCell.setCellValue(report.title());
            titleCell.setCellStyle(titleStyle);
            if (report.subtitle() != null && !report.subtitle().isBlank()) {
                sheet.createRow(rowIndex++).createCell(0).setCellValue(report.subtitle());
            }
            rowIndex++;

            int headerRow = rowIndex;
            Row header = sheet.createRow(rowIndex++);
            for (int c = 0; c < report.headers().size(); c++) {
                Cell cell = header.createCell(c);
                cell.setCellValue(report.headers().get(c));
                cell.setCellStyle(headerStyle);
            }

            List<List<Object>> rows = report.rows();
            int[] maxChars = new int[report.headers().size()];
            for (int c = 0; c < maxChars.length; c++) {
                maxChars[c] = report.headers().get(c).length();
            }
            for (int i = 0; i < rows.size(); i++) {
                boolean totals = report.hasTotalsRow() && i == rows.size() - 1;
                Row row = sheet.createRow(rowIndex++);
                for (int c = 0; c < rows.get(i).size(); c++) {
                    Object value = rows.get(i).get(c);
                    Cell cell = row.createCell(c);
                    writeValue(cell, value, dateStyle, moneyStyle, intStyle);
                    if (totals) {
                        CellStyle bold = workbook.createCellStyle();
                        bold.cloneStyleFrom(cell.getCellStyle());
                        bold.setFont(boldFont);
                        cell.setCellStyle(bold);
                    }
                    if (c < maxChars.length) {
                        maxChars[c] = Math.max(maxChars[c], TabularReport.text(value).length());
                    }
                }
            }

            rowIndex++;
            for (String note : report.notes()) {
                sheet.createRow(rowIndex++).createCell(0).setCellValue(note);
            }

            for (int c = 0; c < maxChars.length; c++) {
                sheet.setColumnWidth(c, Math.min(60, maxChars[c] + 3) * 256);
            }
            sheet.createFreezePane(0, headerRow + 1);
            workbook.write(out);
        }
    }

    private static void writeValue(Cell cell, Object value, CellStyle dateStyle, CellStyle moneyStyle,
                                   CellStyle intStyle) {
        if (value instanceof LocalDate date) {
            cell.setCellValue(java.sql.Date.valueOf(date));
            cell.setCellStyle(dateStyle);
        } else if (value instanceof BigDecimal amount) {
            cell.setCellValue(amount.doubleValue());
            cell.setCellStyle(moneyStyle);
        } else if (value instanceof Number number) {
            cell.setCellValue(number.doubleValue());
            cell.setCellStyle(intStyle);
        } else {
            cell.setCellValue(value == null ? "" : value.toString());
        }
    }

    static String sheetName(String title) {
        String name = title.replaceAll("[\\\\/?*\\[\\]:]", " ").trim();
        if (name.isEmpty()) {
            name = "Izvještaj";
        }
        return name.length() > 31 ? name.substring(0, 31) : name;
    }
}

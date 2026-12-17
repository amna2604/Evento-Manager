package ba.evento.manager.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

/**
 * Izvjestaj u obliku tabele. Isti objekat se prikazuje na ekranu i izvozi u PDF.
 * @param numericColumns indeksi kolona s brojevima (poravnavaju se udesno)
 * @param hasTotalsRow   ako je true, zadnji red u tabeli je red s ukupnim vrijednostima
 * @param notes          napomene ispod tabele
 */

public record TabularReport(
        String title,
        String subtitle,
        List<String> headers,
        List<List<Object>> rows,
        Set<Integer> numericColumns,
        boolean hasTotalsRow,
        List<String> notes) {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy. HH:mm");
    private static final String[] MONTHS = {"Januar", "Februar", "Mart", "April", "Maj", "Juni",
            "Juli", "August", "Septembar", "Oktobar", "Novembar", "Decembar"};

    public boolean isEmpty() {
        return rows.isEmpty();
    }
    public static String text(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof LocalDate date) {
            return date(date);
        }
        if (value instanceof BigDecimal amount) {
            return number(amount);
        }
        return value.toString();
    }

    public static String date(LocalDate date) {
        return date == null ? "" : DATE.format(date);
    }

    public static String dateTime(LocalDateTime dateTime) {
        return dateTime == null ? "" : DATE_TIME.format(dateTime);
    }
    public static String month(YearMonth month) {
        return MONTHS[month.getMonthValue() - 1] + " " + month.getYear();
    }

    public static String number(BigDecimal amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setDecimalSeparator(',');
        symbols.setGroupingSeparator('.');
        return new DecimalFormat("#,##0.00", symbols).format(amount);
    }
}

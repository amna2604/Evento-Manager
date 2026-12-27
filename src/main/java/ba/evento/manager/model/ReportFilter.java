package ba.evento.manager.model;

import java.time.LocalDate;
public record ReportFilter(
        LocalDate from,
        LocalDate to,
        Long cityId,
        String cityName,
        Long clientId,
        String clientName,
        SalesGrouping grouping) {
}

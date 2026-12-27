package ba.evento.manager.service;

import ba.evento.manager.dao.EquipmentDao;
import ba.evento.manager.dao.StatsDao;
import ba.evento.manager.model.Equipment;
import ba.evento.manager.model.FieldHolding;
import ba.evento.manager.model.MovementType;
import ba.evento.manager.model.ReportFilter;
import ba.evento.manager.model.ReportType;
import ba.evento.manager.util.Formats;
import ba.evento.manager.util.TabularReport;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ReportService {

    private final StatsDao statsDao = new StatsDao();
    private final EquipmentDao equipmentDao = new EquipmentDao();

    public TabularReport build(ReportType type, ReportFilter filter) {
        return switch (type) {
            case MONTHLY_PROMOTIONS -> monthlyPromotions(filter);
            case SALES_AND_FREE -> salesAndFree(filter);
            case EQUIPMENT_STATE -> equipmentState();
            case EQUIPMENT_MOVEMENT -> equipmentMovement(filter);
            case ALLOWANCES -> allowances(filter);
            case BY_CLIENT -> byClient(filter);
        };
    }

    private TabularReport monthlyPromotions(ReportFilter f) {
        List<List<Object>> rows = new ArrayList<>(statsDao.monthlyPromotions(f.from(), f.to(), f.cityId()));
        int promoters = 0;
        Map<String, Integer> byStatus = new LinkedHashMap<>();
        for (List<Object> row : rows) {
            promoters += (Integer) row.get(7);
            byStatus.merge((String) row.get(6), 1, Integer::sum);
        }
        List<String> notes = new ArrayList<>();
        if (!byStatus.isEmpty()) {
            List<String> parts = new ArrayList<>();
            byStatus.forEach((status, count) -> parts.add(status + ": " + count));
            notes.add("Po statusu: " + String.join(", ", parts));
        }
        int count = rows.size();
        if (count > 0) {
            rows.add(totalsRow(8, 1, "Ukupno: " + count + " promocija", 7, promoters));
        }
        return new TabularReport(
                "Mjesečni izvještaj o promocijama",
                subtitleForMonth(f),
                List.of("Datum", "Promocija", "Klijent", "Grad", "Lokacija", "Koordinator", "Status", "Promotera"),
                rows, Set.of(7), count > 0, notes, -1);
    }

    private TabularReport salesAndFree(ReportFilter f) {
        List<List<Object>> rows = new ArrayList<>(
                statsDao.sales(f.from(), f.to(), f.cityId(), f.clientId(), f.grouping()));
        int[] sums = new int[5];
        for (List<Object> row : rows) {
            for (int i = 0; i < 5; i++) {
                sums[i] += (Integer) row.get(i + 1);
            }
        }
        boolean hasRows = !rows.isEmpty();
        if (hasRows) {
            List<Object> total = new ArrayList<>();
            total.add("Ukupno");
            for (int sum : sums) {
                total.add(sum);
            }
            rows.add(total);
        }
        return new TabularReport(
                "Prodaja i podijeljeni gratisi",
                subtitleForPeriod(f, true) + " | Grupisano po: " + f.grouping(),
                List.of(f.grouping().columnTitle(), "Poslano", "Prodano", "Gratis poslano",
                        "Gratis podijeljeno", "Preostalo"),
                rows, Set.of(1, 2, 3, 4, 5), hasRows, List.of(), 2);
    }

    private TabularReport equipmentState() {
        List<Equipment> equipment = equipmentDao.findAll();
        List<List<Object>> rows = new ArrayList<>();
        int total = 0;
        int field = 0;
        for (Equipment e : equipment) {
            rows.add(List.of(e.name(), e.category() == null ? "-" : e.category(),
                    e.totalQty(), e.fieldQty(), e.warehouseQty()));
            total += e.totalQty();
            field += e.fieldQty();
        }
        boolean hasRows = !rows.isEmpty();
        if (hasRows) {
            rows.add(List.of("Ukupno", "", total, field, total - field));
        }

        List<String> notes = new ArrayList<>();
        Map<String, List<String>> byCity = new LinkedHashMap<>();
        for (FieldHolding h : equipmentDao.findFieldHoldings()) {
            byCity.computeIfAbsent(h.cityName(), k -> new ArrayList<>()).add(h.equipmentName() + " x" + h.qty());
        }
        byCity.forEach((city, items) -> notes.add("Zaduženo u gradu " + city + ": " + String.join(", ", items)));

        return new TabularReport(
                "Stanje promotivne opreme",
                "Stanje na dan " + Formats.date(LocalDate.now()),
                List.of("Oprema", "Kategorija", "Ukupno", "Na terenu", "U skladištu"),
                rows, Set.of(2, 3, 4), hasRows, notes, -1);
    }

    private TabularReport equipmentMovement(ReportFilter f) {
        List<List<Object>> rows = statsDao.equipmentMovements(f.from(), f.to(), f.cityId());
        int sent = 0;
        int returned = 0;
        for (List<Object> row : rows) {
            int qty = (Integer) row.get(5);
            if (MovementType.POSLANO.label().equals(row.get(4))) {
                sent += qty;
            } else {
                returned += qty;
            }
        }
        List<String> notes = rows.isEmpty() ? List.of()
                : List.of("Ukupno poslano: " + sent + " kom, ukupno vraćeno: " + returned + " kom.");
        return new TabularReport(
                "Kretanje promotivne opreme",
                subtitleForPeriod(f, false),
                List.of("Datum", "Oprema", "Grad", "Promocija", "Tip", "Količina", "Napomena"),
                rows, Set.of(5), false, notes, -1);
    }

    private TabularReport allowances(ReportFilter f) {
        List<List<Object>> rows = new ArrayList<>(statsDao.allowances(f.from(), f.to(), f.cityId()));
        List<String> cities = new ArrayList<>();
        List<BigDecimal> amounts = new ArrayList<>();
        for (List<Object> row : rows) {
            cities.add((String) row.get(1));
            amounts.add((BigDecimal) row.get(4));
        }
        BigDecimal total = AllowanceCalculator.total(amounts);

        List<String> notes = new ArrayList<>();
        notes.add("Uključene su samo završene promocije.");
        Map<String, BigDecimal> byCity = AllowanceCalculator.totalByCity(cities, amounts);
        if (byCity.size() > 1) {
            byCity.forEach((city, sum) -> notes.add("Ukupno za " + city + ": " + Formats.money(sum)));
        }

        boolean hasRows = !rows.isEmpty();
        if (hasRows) {
            rows.add(totalsRow(5, 2, "Ukupno (" + rows.size() + " dnevnica)", 4, total));
        }
        return new TabularReport(
                "Obračun dnevnica",
                subtitleForMonth(f),
                List.of("Datum", "Grad", "Lokacija", "Promotor", "Dnevnica (KM)"),
                rows, Set.of(4), hasRows, notes, -1);
    }

    private TabularReport byClient(ReportFilter f) {
        List<List<Object>> rows = new ArrayList<>(
                statsDao.completedByClient(f.from(), f.to(), f.cityId(), f.clientId()));
        int sold = 0;
        int free = 0;
        for (List<Object> row : rows) {
            sold += (Integer) row.get(4);
            free += (Integer) row.get(5);
        }
        boolean hasRows = !rows.isEmpty();
        if (hasRows) {
            List<Object> total = new ArrayList<>(totalsRow(6, 1, "Ukupno: " + rows.size() + " promocija", 4, sold));
            total.set(5, free);
            rows.add(total);
        }
        return new TabularReport(
                "Realizovane promocije po klijentu",
                subtitleForPeriod(f, true),
                List.of("Klijent", "Promocija", "Datum", "Grad", "Prodano", "Gratis podijeljeno"),
                rows, Set.of(4, 5), hasRows, List.of(), -1);
    }

    /** Red s ukupnim vrijednostima: jedna celija nosi tekst, jedna vrijednost, ostale su prazne. */
    private static List<Object> totalsRow(int columns, int labelColumn, String label, int valueColumn, Object value) {
        List<Object> row = new ArrayList<>();
        for (int i = 0; i < columns; i++) {
            row.add(i == labelColumn ? label : i == valueColumn ? value : "");
        }
        return row;
    }

    private static String subtitleForMonth(ReportFilter f) {
        String city = f.cityName() == null ? "Svi gradovi" : f.cityName();
        return city + " | " + Formats.month(YearMonth.from(f.from()));
    }

    private static String subtitleForPeriod(ReportFilter f, boolean withClient) {
        StringBuilder sb = new StringBuilder();
        sb.append(f.cityName() == null ? "Svi gradovi" : f.cityName());
        if (withClient) {
            sb.append(" | ").append(f.clientName() == null ? "Svi klijenti" : f.clientName());
        }
        sb.append(" | ").append(Formats.date(f.from())).append(" - ").append(Formats.date(f.to()));
        return sb.toString();
    }
}

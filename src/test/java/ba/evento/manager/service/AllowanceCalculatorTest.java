package ba.evento.manager.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AllowanceCalculatorTest {

    @Test
    void totalSumsAllowancesAndIgnoresNulls() {
        BigDecimal total = AllowanceCalculator.total(java.util.Arrays.asList(
                new BigDecimal("40.00"), new BigDecimal("50.50"), null));
        assertEquals(new BigDecimal("90.50"), total);
    }

    @Test
    void emptyListGivesZero() {
        assertEquals(BigDecimal.ZERO, AllowanceCalculator.total(List.of()));
    }

    @Test
    void totalsAreGroupedByCity() {
        Map<String, BigDecimal> result = AllowanceCalculator.totalByCity(
                List.of("Zenica", "Mostar", "Zenica"),
                List.of(new BigDecimal("40"), new BigDecimal("30"), new BigDecimal("40")));
        assertEquals(new BigDecimal("80"), result.get("Zenica"));
        assertEquals(new BigDecimal("30"), result.get("Mostar"));
        assertEquals(List.of("Zenica", "Mostar"), List.copyOf(result.keySet()));
    }
}

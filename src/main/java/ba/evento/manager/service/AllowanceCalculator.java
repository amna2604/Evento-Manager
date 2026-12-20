package ba.evento.manager.service;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AllowanceCalculator {

    private AllowanceCalculator() {
    }

    public static BigDecimal total(Collection<BigDecimal> allowances) {
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal a : allowances) {
            if (a != null) {
                sum = sum.add(a);
            }
        }
        return sum;
    }

    public static Map<String, BigDecimal> totalByCity(List<String> cities, List<BigDecimal> allowances) {
        Map<String, BigDecimal> result = new LinkedHashMap<>();
        for (int i = 0; i < cities.size(); i++) {
            result.merge(cities.get(i), allowances.get(i), BigDecimal::add);
        }
        return result;
    }
}

package ba.evento.manager.model;

import java.math.BigDecimal;

public record Promoter(
        long id,
        String fullName,
        String phone,
        long cityId,
        String cityName,
        boolean active,
        int promotionsThisMonth,
        BigDecimal allowanceThisMonth,
        String photo) {

    @Override
    public String toString() {
        return fullName;
    }
}

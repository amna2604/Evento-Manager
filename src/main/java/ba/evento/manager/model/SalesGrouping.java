package ba.evento.manager.model;

public enum SalesGrouping {
    PRODUCT("Proizvod", "p.name"),
    PROMOTION("Promocija", "CONCAT(pr.title, ' (', DATE_FORMAT(pr.promo_date, '%d.%m.%Y.'), ')')"),
    CITY("Grad", "ci.name"),
    CLIENT("Klijent", "cl.name");

    private final String label;
    private final String sqlExpression;

    SalesGrouping(String label, String sqlExpression) {
        this.label = label;
        this.sqlExpression = sqlExpression;
    }
    public String sqlExpression() {
        return sqlExpression;
    }

    @Override
    public String toString() {
        return label;
    }
}

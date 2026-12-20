package ba.evento.manager.model;

public enum SalesGrouping {
    PRODUCT("Proizvod", "Proizvod", "p.name"),
    PROMOTION("Promocija", "Promocija", "CONCAT(pr.title, ' (', DATE_FORMAT(pr.promo_date, '%d.%m.%Y.'), ')')"),
    CITY("Grad", "Grad", "ci.name"),
    CLIENT("Klijent", "Klijent", "cl.name");

    private final String label;
    private final String columnTitle;
    private final String sqlExpression;

    SalesGrouping(String label, String columnTitle, String sqlExpression) {
        this.label = label;
        this.columnTitle = columnTitle;
        this.sqlExpression = sqlExpression;
    }

    public String columnTitle() {
        return columnTitle;
    }

    public String sqlExpression() {
        return sqlExpression;
    }

    @Override
    public String toString() {
        return label;
    }
}

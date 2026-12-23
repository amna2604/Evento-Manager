package ba.evento.manager.model;

public enum ReportType {
    MONTHLY_PROMOTIONS("Mjesečni izvještaj o promocijama po gradu", true, false, true, false, false),
    SALES_AND_FREE("Pregled prodaje i podijeljenih gratisa", false, true, true, true, true),
    EQUIPMENT_STATE("Pregled stanja opreme", false, false, false, false, false),
    EQUIPMENT_MOVEMENT("Kretanje opreme", false, true, true, false, false),
    ALLOWANCES("Obračun dnevnica po gradu i mjesecu", true, false, true, false, false),
    BY_CLIENT("Realizovane promocije po klijentu", false, true, true, true, false);

    private final String label;
    private final boolean usesMonth;
    private final boolean usesPeriod;
    private final boolean usesCity;
    private final boolean usesClient;
    private final boolean usesGrouping;

    ReportType(String label, boolean usesMonth, boolean usesPeriod, boolean usesCity,
               boolean usesClient, boolean usesGrouping) {
        this.label = label;
        this.usesMonth = usesMonth;
        this.usesPeriod = usesPeriod;
        this.usesCity = usesCity;
        this.usesClient = usesClient;
        this.usesGrouping = usesGrouping;
    }

    public boolean usesMonth() {
        return usesMonth;
    }

    public boolean usesPeriod() {
        return usesPeriod;
    }

    public boolean usesCity() {
        return usesCity;
    }

    public boolean usesClient() {
        return usesClient;
    }

    public boolean usesGrouping() {
        return usesGrouping;
    }

    @Override
    public String toString() {
        return label;
    }
}

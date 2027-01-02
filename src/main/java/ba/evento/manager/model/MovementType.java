package ba.evento.manager.model;

public enum MovementType {
    POSLANO("Poslano"),
    VRACENO("Vraćeno");

    private final String label;

    MovementType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}

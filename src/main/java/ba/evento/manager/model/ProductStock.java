package ba.evento.manager.model;
public record ProductStock(long id, String name, String clientName, int stockQty) {

    @Override
    public String toString() {
        return name;
    }
}

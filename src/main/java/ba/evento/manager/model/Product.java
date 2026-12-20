package ba.evento.manager.model;

public record Product(long id, String name, Long clientId, String clientName, int stockQty) {

    @Override
    public String toString() {
        return name;
    }
}
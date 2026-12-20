package ba.evento.manager.model;
public record Equipment(long id, String name, String category, int totalQty, int fieldQty) {

    public int warehouseQty() {
        return totalQty - fieldQty;
    }

    @Override
    public String toString() {
        return name;
    }
}

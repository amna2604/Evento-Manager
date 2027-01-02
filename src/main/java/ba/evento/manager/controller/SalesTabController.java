package ba.evento.manager.controller;

import ba.evento.manager.dao.ClientDao;
import ba.evento.manager.dao.ProductDao;
import ba.evento.manager.dao.PromotionProductDao;
import ba.evento.manager.model.Client;
import ba.evento.manager.model.Product;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.model.PromotionProduct;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.Chips;
import ba.evento.manager.util.Dialogs;
import ba.evento.manager.util.FormDialog;
import ba.evento.manager.util.Validators;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.HBox;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.ToIntFunction;

/** Kartica "Prodaja i gratisi": kolicine po proizvodu, mijenjaju se direktno u tabeli. */
public class SalesTabController {

    private static final String STOCK_IN = "Prijem (dodaj na zalihu)";
    private static final String STOCK_OUT = "Izdavanje (skini sa zalihe)";
    private static final String QUANTITY_ERROR = "Unesite količinu kao cijeli broj, npr. 100.";

    @FXML
    private TableView<PromotionProduct> table;
    @FXML
    private TableColumn<PromotionProduct, String> productColumn;
    @FXML
    private TableColumn<PromotionProduct, Integer> sentColumn;
    @FXML
    private TableColumn<PromotionProduct, Integer> soldColumn;
    @FXML
    private TableColumn<PromotionProduct, Integer> freeSentColumn;
    @FXML
    private TableColumn<PromotionProduct, Integer> freeGivenColumn;
    @FXML
    private TableColumn<PromotionProduct, Integer> remainingColumn;
    @FXML
    private HBox buttonBar;
    @FXML
    private Button addButton;
    @FXML
    private Button removeButton;
    @FXML
    private Button newProductButton;
    @FXML
    private Button stockButton;
    @FXML
    private Label hintLabel;
    @FXML
    private Label totalsLabel;

    private final PromotionProductDao dao = new PromotionProductDao();
    private final ProductDao productDao = new ProductDao();
    private final ObservableList<PromotionProduct> items = FXCollections.observableArrayList();
    private Promotion promotion;
    private boolean editable;

    @FXML
    private void initialize() {
        productColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().productName()));
        quantityColumn(sentColumn, PromotionProduct::sentQty,
                (p, v) -> p.withQuantities(v, p.soldQty(), p.freeSent(), p.freeGiven(), p.remainingQty()));
        quantityColumn(soldColumn, PromotionProduct::soldQty,
                (p, v) -> p.withQuantities(p.sentQty(), v, p.freeSent(), p.freeGiven(), p.remainingQty()));
        quantityColumn(freeSentColumn, PromotionProduct::freeSent,
                (p, v) -> p.withQuantities(p.sentQty(), p.soldQty(), v, p.freeGiven(), p.remainingQty()));
        quantityColumn(freeGivenColumn, PromotionProduct::freeGiven,
                (p, v) -> p.withQuantities(p.sentQty(), p.soldQty(), p.freeSent(), v, p.remainingQty()));
        quantityColumn(remainingColumn, PromotionProduct::remainingQty,
                (p, v) -> p.withQuantities(p.sentQty(), p.soldQty(), p.freeSent(), p.freeGiven(), v));
        table.setItems(items);
        table.setPlaceholder(new Label("Za ovu promociju još nije dodan nijedan proizvod."));
    }

    private void quantityColumn(TableColumn<PromotionProduct, Integer> column, ToIntFunction<PromotionProduct> getter,
                                BiFunction<PromotionProduct, Integer, PromotionProduct> setter) {
        column.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(getter.applyAsInt(c.getValue())));
        column.setCellFactory(TextFieldTableCell.forTableColumn(Chips.integerConverter()));
        column.setOnEditCommit(event -> {
            Integer value = event.getNewValue();
            if (value == null || value < 0) {
                Dialogs.warning(table.getScene().getWindow(), "Unesite cijeli broj veći ili jednak nuli.");
                table.refresh();
                return;
            }
            PromotionProduct updated = setter.apply(event.getRowValue(), value);
            Dialogs.run(table.getScene().getWindow(), () -> {
                dao.update(updated);
                items.set(event.getTablePosition().getRow(), updated);
                updateTotals();
            });
        });
    }

    void show(Promotion promotion, boolean editable) {
        this.promotion = promotion;
        items.setAll(dao.findByPromotion(promotion.id()));
        this.editable = editable;
        table.setEditable(editable);
        // gratise mijenja samo menadžer; koordinator ih vidi, ali polja su mu zaključana
        freeSentColumn.setEditable(Session.canEditFreeItems());
        freeGivenColumn.setEditable(Session.canEditFreeItems());
        for (var node : List.of(newProductButton, stockButton)) {
            node.setVisible(Session.isManager());
            node.setManaged(Session.isManager());
        }
        for (var node : List.of(addButton, removeButton)) {
            node.setVisible(editable);
            node.setManaged(editable);
        }
        hintLabel.setText(editable
                ? (Session.canEditFreeItems() ? "Količine se mijenjaju dvostrukim klikom na ćeliju."
                : "Količine se mijenjaju dvostrukim klikom na ćeliju. Broj gratisa mijenja samo menadžer.")
                : "Podaci su zaključani (promocija je otkazana ili je izvještaj odobren) ili nemate pravo izmjene.");
        updateTotals();
    }

    private void updateTotals() {
        int sold = items.stream().mapToInt(PromotionProduct::soldQty).sum();
        int free = items.stream().mapToInt(PromotionProduct::freeGiven).sum();
        totalsLabel.setText("Ukupno prodano: " + sold + "   |   Podijeljeno gratisa: " + free);
    }

    @FXML
    private void onAdd() {
        List<Long> used = items.stream().map(PromotionProduct::productId).toList();
        List<Product> available = productDao.findAll().stream().filter(p -> !used.contains(p.id())).toList();
        if (available.isEmpty()) {
            Dialogs.info(table.getScene().getWindow(), "Proizvodi", "Svi proizvodi su već dodani ovoj promociji.");
            return;
        }
        FormDialog form = new FormDialog("Dodaj proizvod", table.getScene().getWindow());
        ComboBox<Product> product = form.add("Proizvod", new ComboBox<>());
        product.getItems().setAll(available);
        product.setMaxWidth(Double.MAX_VALUE);
        form.addNote("Količine možete upisati nakon dodavanja, direktno u tabeli.");
        if (form.showAndConfirm("Dodaj", () -> product.getValue() == null ? "Izaberite proizvod." : null)) {
            Dialogs.run(table.getScene().getWindow(), () -> {
                dao.add(promotion.id(), product.getValue().id());
                items.setAll(dao.findByPromotion(promotion.id()));
                updateTotals();
            });
        }
    }

    @FXML
    private void onRemove() {
        PromotionProduct selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(table.getScene().getWindow(), "Uklanjanje", "Izaberite proizvod u tabeli.");
            return;
        }
        if (!Session.canEditFreeItems() && (selected.freeSent() > 0 || selected.freeGiven() > 0)) {
            // uklanjanjem reda koordinator bi obrisao i evidenciju gratisa
            Dialogs.warning(table.getScene().getWindow(), "Proizvod ima evidentirane gratise, pa ga može ukloniti samo menadžer.");
            return;
        }
        if (Dialogs.confirm(table.getScene().getWindow(), "Uklanjanje", "Ukloniti proizvod \"" + selected.productName() + "\" s promocije?")) {
            Dialogs.run(table.getScene().getWindow(), () -> {
                dao.delete(selected.id());
                items.remove(selected);
                updateTotals();
            });
        }
    }

    // ---------- katalog proizvoda (samo menadžer) ----------

    @FXML
    private void onNewProduct() {
        FormDialog form = new FormDialog("Novi proizvod", table.getScene().getWindow());
        TextField name = form.add("Naziv", new TextField());
        name.setPromptText("npr. Kafa Aroma 200g");
        ComboBox<Client> client = form.add("Klijent", new ComboBox<>());
        client.getItems().setAll(new ClientDao().findAll());
        client.getItems().stream().filter(c -> c.id() == promotion.clientId()).findFirst().ifPresent(client::setValue);
        client.setMaxWidth(Double.MAX_VALUE);
        TextField stock = form.add("Početna zaliha", new TextField("0"));
        if (editable) {
            form.addNote("Proizvod se dodaje u bazu i odmah na ovu promociju.");
        }
        boolean ok = form.showAndConfirm("Spremi", () -> {
            String error = Validators.productNameError(name.getText());
            if (error != null) {
                return error;
            }
            String wanted = Validators.normalize(name.getText());
            if (productDao.findAll().stream().anyMatch(p -> p.name().equalsIgnoreCase(wanted))) {
                return "Proizvod s tim nazivom već postoji.";
            }
            return Validators.parseQuantity(stock.getText()).isEmpty() ? QUANTITY_ERROR : null;
        });
        if (!ok) {
            return;
        }
        Dialogs.run(table.getScene().getWindow(), () -> {
            long id = productDao.insert(Validators.normalize(name.getText()),
                    client.getValue() == null ? null : client.getValue().id(), 0);
            int initial = Validators.parseQuantity(stock.getText()).orElseThrow();
            if (initial > 0) {
                productDao.adjustStock(id, initial, "Početno stanje", Session.user().id());
            }
            if (editable) {
                dao.add(promotion.id(), id);
                items.setAll(dao.findByPromotion(promotion.id()));
            }
        });
    }

    @FXML
    private void onAdjustStock() {
        FormDialog form = new FormDialog("Promjena zalihe", table.getScene().getWindow());
        ComboBox<Product> product = form.add("Proizvod", new ComboBox<>());
        product.getItems().setAll(productDao.findAll());
        product.setMaxWidth(Double.MAX_VALUE);
        Label current = form.add("Trenutna zaliha", new Label("-"));
        product.valueProperty().addListener((obs, old, now) ->
                current.setText(now == null ? "-" : now.stockQty() + " kom"));
        PromotionProduct selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            product.getItems().stream().filter(p -> p.id() == selected.productId()).findFirst()
                    .ifPresent(product::setValue);
        }
        ComboBox<String> direction = form.add("Promjena", new ComboBox<>());
        direction.getItems().setAll(STOCK_IN, STOCK_OUT);
        direction.setValue(STOCK_IN);
        direction.setMaxWidth(Double.MAX_VALUE);
        TextField qty = form.add("Količina (kom)", new TextField());
        qty.setPromptText("npr. 100");
        TextField reason = form.add("Razlog", new TextField());

        boolean ok = form.showAndConfirm("Primijeni", () -> {
            if (product.getValue() == null) {
                return "Izaberite proizvod.";
            }
            int amount = Validators.parseQuantity(qty.getText()).orElse(0);
            if (amount == 0) {
                return QUANTITY_ERROR;
            }
            return STOCK_OUT.equals(direction.getValue()) && amount > product.getValue().stockQty()
                    ? "Na zalihi ima samo " + product.getValue().stockQty() + " kom." : null;
        });
        if (!ok) {
            return;
        }
        int amount = Validators.parseQuantity(qty.getText()).orElseThrow();
        int delta = STOCK_OUT.equals(direction.getValue()) ? -amount : amount;
        Dialogs.run(table.getScene().getWindow(), () -> {
            productDao.adjustStock(product.getValue().id(), delta,
                    Validators.isBlank(reason.getText()) ? null : reason.getText().trim(), Session.user().id());
            Dialogs.info(table.getScene().getWindow(), "Zaliha", "Nova zaliha za \"" + product.getValue().name()
                    + "\": " + (product.getValue().stockQty() + delta) + " kom.");
        });
    }
}

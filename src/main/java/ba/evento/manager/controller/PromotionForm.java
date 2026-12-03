package ba.evento.manager.controller;

import ba.evento.manager.dao.CityDao;
import ba.evento.manager.dao.ClientDao;
import ba.evento.manager.dao.UserDao;
import ba.evento.manager.model.City;
import ba.evento.manager.model.Client;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.model.Role;
import ba.evento.manager.model.User;
import ba.evento.manager.util.AppConfig;
import ba.evento.manager.util.FormDialog;
import ba.evento.manager.util.Formats;
import ba.evento.manager.util.Validators;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Dijalog za kreiranje i izmjenu promocije (samo menadzer). */
final class PromotionForm {

    private static final User NO_COORDINATOR =
            new User(0, "", "", "— nije dodijeljen —", Role.KOORDINATOR, null, null, true);

    private PromotionForm() {
    }

    /** @param existing promocija koja se mijenja, ili null za novu */
    static Optional<Promotion> show(Window owner, Promotion existing) {
        FormDialog form = new FormDialog(existing == null ? "Nova promocija" : "Izmjena promocije", owner);

        ComboBox<Client> client = form.add("Klijent", new ComboBox<>());
        client.getItems().setAll(new ClientDao().findAll());
        ComboBox<City> city = form.add("Grad", new ComboBox<>());
        city.getItems().setAll(new CityDao().findAll());
        TextField title = form.add("Naziv", new TextField());
        title.setPromptText("Ostavite prazno za automatski naziv (Klijent – Grad)");
        TextField location = form.add("Lokacija", new TextField());
        location.setPromptText("Npr. Konzum Zenica, Fra Ivana Jukića 2");
        DatePicker date = form.add("Datum", new DatePicker(LocalDate.now().plusDays(7)));
        ComboBox<User> coordinator = form.add("Koordinator", new ComboBox<>());
        Label coordinatorHint = new Label("Koordinator iz grada održavanja dobija obavijest i bira promotere.");
        coordinatorHint.getStyleClass().add("muted");
        coordinatorHint.setWrapText(true);
        form.add("", coordinatorHint);
        Spinner<Integer> promoterCount = form.add("Broj promotera", new Spinner<>(1, 50, 2));
        promoterCount.setEditable(true);
        TextField allowance = form.add("Dnevnica (KM)", new TextField(Formats.number(AppConfig.defaultAllowance())));
        TextArea notes = form.add("Opis i napomene", new TextArea());
        notes.setPromptText("Npr. uniforma (crna majica), dolazak 30 min ranije, posebni zahtjevi klijenta...");
        notes.setPrefRowCount(4);
        notes.setWrapText(true);
        for (ComboBox<?> box : List.of(client, city, coordinator)) {
            box.setMaxWidth(Double.MAX_VALUE);
        }

        UserDao userDao = new UserDao();
        city.valueProperty().addListener((obs, old, now) -> {
            List<User> options = new ArrayList<>();
            options.add(NO_COORDINATOR);
            if (now != null) {
                options.addAll(userDao.findCoordinators(now.id()));
            }
            coordinator.getItems().setAll(options);
            coordinator.setValue(options.size() > 1 ? options.get(1) : NO_COORDINATOR);
        });

        if (existing != null) {
            client.getItems().stream().filter(c -> c.id() == existing.clientId()).findFirst().ifPresent(client::setValue);
            city.getItems().stream().filter(c -> c.id() == existing.cityId()).findFirst().ifPresent(city::setValue);
            title.setText(existing.title());
            location.setText(existing.location());
            date.setValue(existing.date());
            notes.setText(existing.notes());
            promoterCount.getValueFactory().setValue(existing.requiredPromoters());
            allowance.setText(Formats.number(existing.allowance()));
            if (existing.coordinatorId() != null) {
                coordinator.getItems().stream().filter(u -> u.id() == existing.coordinatorId())
                        .findFirst().ifPresent(coordinator::setValue);
            }
        }

        boolean confirmed = form.showAndConfirm("Spremi", () -> {
            if (client.getValue() == null) {
                return "Izaberite klijenta.";
            }
            if (city.getValue() == null) {
                return "Izaberite grad.";
            }
            if (date.getValue() == null) {
                return "Izaberite datum održavanja.";
            }
            if (coordinator.getItems().size() > 1
                    && (coordinator.getValue() == null || coordinator.getValue().id() == 0)) {
                return "Izaberite koordinatora iz grada " + city.getValue().name() + ".";
            }
            if (coordinator.getItems().size() <= 1) {
                return "Grad " + city.getValue().name() + " nema koordinatora. Prvo dodajte korisnika "
                        + "s ulogom Koordinator (Postavke > Korisnici).";
            }
            if (Validators.parseAmount(allowance.getText()).isEmpty()) {
                return "Unesite ispravan iznos dnevnice.";
            }
            if (promoterCount.getValue() == null || promoterCount.getValue() < 1) {
                return "Broj promotera mora biti barem 1.";
            }
            return null;
        });
        if (!confirmed) {
            return Optional.empty();
        }

        String name = Validators.isBlank(title.getText())
                ? client.getValue().name() + " – " + city.getValue().name()
                : title.getText().trim();
        Long coordinatorId = coordinator.getValue() == null || coordinator.getValue().id() == 0
                ? null : coordinator.getValue().id();
        String locationText = Validators.isBlank(location.getText()) ? null : location.getText().trim();
        String notesText = Validators.isBlank(notes.getText()) ? null : notes.getText().trim();

        BigDecimal amount = Validators.parseAmount(allowance.getText()).orElseThrow();
        int promoters = promoterCount.getValue();
        if (existing == null) {
            return Optional.of(Promotion.create(name, client.getValue().id(), city.getValue().id(),
                    locationText, date.getValue(), coordinatorId, notesText, promoters, amount));
        }
        return Optional.of(new Promotion(existing.id(), name, client.getValue().id(), client.getValue().name(),
                city.getValue().id(), city.getValue().name(), locationText, date.getValue(), existing.status(),
                coordinatorId, null, notesText, existing.reportStatus(), promoters, amount,
                existing.assignedPromoters()));
    }
}

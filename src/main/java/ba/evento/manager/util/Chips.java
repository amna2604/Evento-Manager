package ba.evento.manager.util;

import ba.evento.manager.model.PromotionStatus;
import ba.evento.manager.model.ReportStatus;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.util.StringConverter;

import java.util.Locale;

/** Obojene oznake za statuse promocija i izvjestaja. */
public final class Chips {

    private Chips() {
    }

    public static Label status(PromotionStatus status) {
        return chip(status.label(), "chip-" + status.name().toLowerCase(Locale.ROOT));
    }

    public static Label report(ReportStatus status) {
        return chip(status.label(), "chip-" + status.name().toLowerCase(Locale.ROOT));
    }

    private static Label chip(String text, String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().addAll("chip", styleClass);
        return label;
    }

    /** Celija tabele koja status prikazuje kao obojenu oznaku. */
    public static <S> TableCell<S, PromotionStatus> statusCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(PromotionStatus item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : status(item));
            }
        };
    }

    public static <S> TableCell<S, ReportStatus> reportCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(ReportStatus item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : report(item));
            }
        };
    }

    /** Pretvara tekst u cijeli broj za izmjenu u tabeli; neispravan unos postaje -1 i odbacuje se. */
    public static StringConverter<Integer> integerConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(Integer value) {
                return value == null ? "" : value.toString();
            }

            @Override
            public Integer fromString(String text) {
                return Validators.parseQuantity(text).orElse(-1);
            }
        };
    }
}

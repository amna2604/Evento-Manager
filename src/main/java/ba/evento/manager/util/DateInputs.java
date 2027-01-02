package ba.evento.manager.util;

import javafx.scene.control.DatePicker;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public final class DateInputs {

    public static final String FORMAT_HINT = "DD/MM/GGGG";

    // STRICT: 31/02/2026 je greška, a ne 28/02/2026
    private static final DateTimeFormatter INPUT =
            DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private DateInputs() {
    }

    public static DatePicker create(LocalDate value) {
        DatePicker picker = new DatePicker(value);
        setup(picker);
        return picker;
    }

    public static void setup(DatePicker picker) {
        picker.setPromptText(FORMAT_HINT);
        picker.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return Formats.date(date);
            }

            @Override
            public LocalDate fromString(String text) {
                return parse(text);
            }
        });
    }

    public static LocalDate commit(DatePicker picker) {
        LocalDate typed = parse(picker.getEditor().getText());
        picker.setValue(typed);
        return typed;
    }

    static LocalDate parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = text.strip().replaceAll("[.\\-]", "/").replaceAll("\\s+", "").replaceAll("/$", "");
        try {
            return LocalDate.parse(normalized, INPUT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}

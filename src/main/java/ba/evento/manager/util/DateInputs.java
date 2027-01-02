package ba.evento.manager.util;

import javafx.scene.control.DatePicker;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public final class DateInputs {

    public static final String FORMAT_HINT = "dd.MM.yyyy.";
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");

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
                return date == null ? "" : FORMATTER.format(date) + ".";
            }

            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.isBlank()) {
                    return null;
                }
                String cleaned = text.trim();
                if (cleaned.endsWith(".")) {
                    cleaned = cleaned.substring(0, cleaned.length() - 1);
                }
                try {
                    return LocalDate.parse(cleaned, FORMATTER);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });
    }

    public static LocalDate commit(DatePicker picker) {
        String text = picker.getEditor().getText();
        if (text == null || text.isBlank()) {
            picker.setValue(null);
            return null;
        }
        LocalDate parsed = picker.getConverter().fromString(text);
        if (parsed != null) {
            picker.setValue(parsed);
        }
        return parsed;
    }
}
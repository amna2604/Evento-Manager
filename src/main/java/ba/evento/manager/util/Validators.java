package ba.evento.manager.util;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.Pattern;

/** Provjere unosa iz formi. Metode koje vracaju String vracaju poruku o gresci ili null. */
public final class Validators {

    private static final Pattern USERNAME = Pattern.compile("[a-z0-9._]{3,30}");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9][0-9 /\\-]{5,19}$");
    private static final Pattern PERSON_NAME = Pattern.compile("^[\\p{L}]+(?:['-][\\p{L}]+)*(?:\\s+[\\p{L}]+(?:['-][\\p{L}]+)*)+$");
    private static final Locale LOCALE_BS = Locale.forLanguageTag("bs-BA");

    private Validators() {
    }

    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /** Uklanja visak razmaka i postavlja veliko pocetno slovo za svaku rijec (podrzava i '-' i '''). */
    public static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim().replaceAll("\\s+", " ");
        if (trimmed.isEmpty()) {
            return "";
        }

        StringBuilder result = new StringBuilder(trimmed.length());
        boolean capitalizeNext = true;
        for (int i = 0; i < trimmed.length(); i++) {
            char ch = trimmed.charAt(i);
            if (ch == ' ' || ch == '-' || ch == '\'') {
                result.append(ch);
                capitalizeNext = true;
            } else if (capitalizeNext) {
                result.append(String.valueOf(ch).toUpperCase(LOCALE_BS));
                capitalizeNext = false;
            } else {
                result.append(String.valueOf(ch).toLowerCase(LOCALE_BS));
            }
        }
        return result.toString();
    }

    public static String personNameError(String value) {
        String normalized = normalize(value);
        if (normalized.isEmpty()) {
            return "Unesite ime i prezime.";
        }
        String[] parts = normalized.split(" ");
        if (parts.length < 2) {
            return "Unesite i ime i prezime (minimalno dvije riječi).";
        }
        if (!PERSON_NAME.matcher(normalized).matches()) {
            return "Ime i prezime može sadržavati samo slova.";
        }
        return null;
    }

    public static String clientNameError(String value) {
        String normalized = normalize(value);
        if (normalized.isEmpty()) {
            return "Unesite naziv klijenta.";
        }
        if (normalized.length() < 2) {
            return "Naziv klijenta mora imati najmanje 2 znaka.";
        }
        return null;
    }

    public static String cityNameError(String value) {
        String normalized = normalize(value);
        if (normalized.isEmpty()) {
            return "Unesite naziv grada.";
        }
        if (normalized.length() < 2) {
            return "Naziv grada mora imati najmanje 2 znaka.";
        }
        return null;
    }

    public static String equipmentNameError(String value) {
        String normalized = normalize(value);
        if (normalized.isEmpty()) {
            return "Unesite naziv opreme.";
        }
        if (normalized.length() < 2) {
            return "Naziv opreme mora imati najmanje 2 znaka.";
        }
        return null;
    }

    public static String productNameError(String value) {
        String normalized = normalize(value);
        if (normalized.isEmpty()) {
            return "Unesite naziv proizvoda.";
        }
        if (normalized.length() < 2) {
            return "Naziv proizvoda mora imati najmanje 2 znaka.";
        }
        return null;
    }

    public static boolean isValidUsername(String username) {
        return username != null && USERNAME.matcher(username).matches();
    }

    public static boolean isValidPhone(String phone) {
        if (isBlank(phone)) {
            return true;
        }
        String trimmed = phone.trim();
        if (!PHONE.matcher(trimmed).matches()) {
            return false;
        }
        // Provjera da stvarno ima izmedju 6 i 15 cifara (ne racunajuci razmake, +, -, /)
        String digitsOnly = trimmed.replaceAll("\\D", "");
        return digitsOnly.length() >= 6 && digitsOnly.length() <= 15;
    }

    public static String passwordError(String password) {
        if (password == null || password.length() < 6) {
            return "Lozinka mora imati najmanje 6 znakova.";
        }
        return null;
    }

    public static OptionalInt parseQuantity(String text) {
        if (isBlank(text)) {
            return OptionalInt.empty();
        }
        try {
            int value = Integer.parseInt(text.trim());
            return value >= 0 ? OptionalInt.of(value) : OptionalInt.empty();
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }

    public static Optional<BigDecimal> parseAmount(String text) {
        if (isBlank(text)) {
            return Optional.empty();
        }
        try {
            BigDecimal value = new BigDecimal(text.trim().replace(',', '.'));
            return value.signum() >= 0 ? Optional.of(value) : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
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
    private static final Pattern PERSON_NAME = Pattern.compile(
            "\\p{Lu}\\p{L}*(?:[-'’]\\p{L}+)*(?: \\p{Lu}\\p{L}*(?:[-'’]\\p{L}+)*)+");
    private static final Pattern CITY_NAME = Pattern.compile("\\p{Lu}\\p{L}+(?:[ -]\\p{L}+)*");
    private static final Pattern ITEM_NAME = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N} .,&'’\"()+/%:!–-]*");
    private static final Pattern GROUPED_NUMBER = Pattern.compile("\\+?\\d{1,3}(\\.\\d{3})+");

    private Validators() {
    }

    public static String normalize(String text) {
        return text == null ? "" : text.strip().replaceAll("\\s+", " ");
    }

    /** Uklanja visak razmaka i postavlja veliko pocetno slovp za svaku rijec (podrzava i '-' i '''). */
    public static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim().replaceAll("\\s+", " ");
        if (trimmed.isEmpty()) {
            return "";
        }

    public static String personNameError(String text) {
        String name = normalize(text);
        if (name.isEmpty()) {
            return "Unesite ime i prezime.";
        }
        if (name.length() > 120 || !PERSON_NAME.matcher(name).matches()) {
            return "Ime i prezime se unose slovima, s velikim početnim slovom, npr. Amna Bećak.";
        }
        return null;
    }

    public static String cityNameError(String text) {
        String name = normalize(text);
        if (name.isEmpty()) {
            return "Unesite naziv grada.";
        }
        if (name.length() > 80 || !CITY_NAME.matcher(name).matches()) {
            return "Naziv grada se unosi slovima, s velikim početnim slovom, npr. Banja Luka.";
        }
        return null;
    }

    public static String clientNameError(String text) {
        return itemNameError(text, "klijenta", "Konzum");
    }

    public static String productNameError(String text) {
        return itemNameError(text, "proizvoda", "Kafa Aroma 200g");
    }

    public static String equipmentNameError(String text) {
        return itemNameError(text, "opreme", "Šator 3x3");
    }

    private static String itemNameError(String text, String what, String example) {
        String name = normalize(text);
        if (name.isEmpty()) {
            return "Unesite naziv " + what + ".";
        }
        boolean hasLetter = name.codePoints().anyMatch(Character::isLetter);
        long lettersAndDigits = name.codePoints().filter(Character::isLetterOrDigit).count();
        if (name.length() > 120 || !hasLetter || lettersAndDigits < 2 || !ITEM_NAME.matcher(name).matches()) {
            return "Naziv " + what + " mora imati najmanje dva znaka i barem jedno slovo, npr. " + example + ".";
        }
        return null;
    }

    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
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
        String number = normalize(text).replaceFirst("(?i)\\s*kom\\.?$", "");
        if (GROUPED_NUMBER.matcher(number).matches()) {
            number = number.replace(".", "");
        }
        try {
            int value = Integer.parseInt(number);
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
package ba.evento.manager.util;

import ba.evento.manager.util.Validators;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidatorsTest {

    @Test
    void usernameRules() {
        Assertions.assertTrue(Validators.isValidUsername("emir.hadzic"));
        assertFalse(Validators.isValidUsername("ab"));
        assertFalse(Validators.isValidUsername("Emir Hadžić"));
    }

    @Test
    void phoneIsOptionalButMustLookLikeAPhone() {
        assertTrue(Validators.isValidPhone(""));
        assertTrue(Validators.isValidPhone("061 123 456"));
        assertFalse(Validators.isValidPhone("abc"));
    }

    @Test
    void passwordNeedsSixCharacters() {
        assertNotNull(Validators.passwordError("12345"));
        assertNull(Validators.passwordError("123456"));
    }

    @Test
    void quantityParsing() {
        assertEquals(12, Validators.parseQuantity(" 12 ").getAsInt());
        assertTrue(Validators.parseQuantity("-1").isEmpty());
        assertTrue(Validators.parseQuantity("1,5").isEmpty());
        assertTrue(Validators.parseQuantity("").isEmpty());
    }

    @Test
    void quantityAcceptsCommonWaysOfWritingANumber() {
        assertEquals(1000, Validators.parseQuantity("1.000").getAsInt());
        assertEquals(100, Validators.parseQuantity("+100").getAsInt());
        assertEquals(100, Validators.parseQuantity("100 kom").getAsInt());
        assertTrue(Validators.parseQuantity("kom").isEmpty());
        assertTrue(Validators.parseQuantity("1.5").isEmpty());
    }

    @Test
    void personNameNeedsFirstAndLastName() {
        for (String ok : new String[]{"Amna Bećak", "Đenana Šehić-Hadžić", "  Ajna   Oparić ", "Ana Marija Perić"}) {
            assertNull(Validators.personNameError(ok), ok);
        }
        for (String bad : new String[]{null, "", ".", "Amna", "amna bećak", "Amna .", "Amna B3ćak", "1 2"}) {
            assertNotNull(Validators.personNameError(bad), bad);
        }
    }

    @Test
    void cityNameHasOnlyLetters() {
        for (String ok : new String[]{"Zenica", "Banja Luka", "Brčko distrikt"}) {
            assertNull(Validators.cityNameError(ok), ok);
        }
        for (String bad : new String[]{"", ".", "5", "Zenica1", "zenica", "Z"}) {
            assertNotNull(Validators.cityNameError(bad), bad);
        }
    }

    @Test
    void clientProductAndEquipmentNamesNeedALetter() {
        for (String ok : new String[]{"DM", "3M", "Kafa Aroma 200g", "Šator 3x3", "Müller d.o.o.", "Sok 100% (1L)"}) {
            assertNull(Validators.clientNameError(ok), ok);
            assertNull(Validators.productNameError(ok), ok);
            assertNull(Validators.equipmentNameError(ok), ok);
        }
        for (String bad : new String[]{"", " ", ".", "...", "5", "123", "A", ".Konzum"}) {
            assertNotNull(Validators.clientNameError(bad), bad);
            assertNotNull(Validators.productNameError(bad), bad);
            assertNotNull(Validators.equipmentNameError(bad), bad);
        }
    }

    @Test
    void amountAcceptsCommaAsDecimalSeparator() {
        assertEquals(new BigDecimal("40.50"), Validators.parseAmount("40,50").orElseThrow());
        assertTrue(Validators.parseAmount("-5").isEmpty());
        assertTrue(Validators.parseAmount("abc").isEmpty());
    }
}

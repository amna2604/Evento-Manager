package ba.evento.manager.util;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DateInputsTest {

    @Test
    void dayComesBeforeMonth() {
        LocalDate expected = LocalDate.of(2026, 12, 5);
        assertEquals(expected, DateInputs.parse("05/12/2026"));
        assertEquals(expected, DateInputs.parse(" 5/12/2026 "));
        assertEquals(expected, DateInputs.parse("05.12.2026."));
    }

    @Test
    void invalidDatesAreRejected() {
        assertNull(DateInputs.parse("31/02/2026"));
        assertNull(DateInputs.parse("12/25/2026"));
        assertNull(DateInputs.parse("5/12/26"));
        assertNull(DateInputs.parse("sutra"));
        assertNull(DateInputs.parse(""));
        assertNull(DateInputs.parse(null));
    }

    @Test
    void datesAreShownInEuropeanFormat() {
        assertEquals("05/12/2026", Formats.date(LocalDate.of(2026, 12, 5)));
    }
}

package com.example.moni;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class CurrencyHelperTest {

    @Test
    public void formatVndInput_addsThousandSeparators() {
        assertEquals("1.000.000", CurrencyHelper.formatVndInput("1000000"));
        assertEquals("50.000", CurrencyHelper.formatVndInput("50000"));
    }

    @Test
    public void sanitizeVndDigits_limitsToMaxDigits() {
        String huge = "11111111111111111111111111";
        String sanitized = CurrencyHelper.sanitizeVndDigits(huge);
        assertEquals(CurrencyHelper.MAX_VND_DIGITS, sanitized.length());
        assertEquals("111111111111111", sanitized);
    }

    @Test
    public void parseAmount_rejectsOversizedVnd_withoutCrashing() {
        NumberFormatException error = assertThrows(NumberFormatException.class, () ->
                CurrencyHelper.parseAmount("11111111111111111111111111", CurrencyHelper.VND));
        assertEquals("too large", error.getMessage());
    }

    @Test
    public void parseAmount_acceptsFormattedVnd() {
        assertEquals(1_000_000.0, CurrencyHelper.parseAmount("1.000.000", CurrencyHelper.VND), 0.001);
    }

    @Test
    public void formatVndInput_doesNotCrashOnHugeInput() {
        String formatted = CurrencyHelper.formatVndInput("11111111111111111111111111");
        assertTrue(formatted.length() > 0);
        assertTrue(formatted.length() < 30);
    }
}

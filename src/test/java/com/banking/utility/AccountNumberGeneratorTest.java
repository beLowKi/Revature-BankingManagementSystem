package com.banking.utility;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * Create a new test suite for AccountNumberGenerator.java. 
 * It should verify its basic functionality as a non-constructable utility class. 
 * Do not make changes to any other file.
 */
class AccountNumberGeneratorTest {

    // Checks that the class can only be constructed internally.
    @Test
    void constructorIsPrivate() {
        Constructor<?>[] constructors = AccountNumberGenerator.class.getDeclaredConstructors();

        assertEquals(1, constructors.length);
        assertTrue(Modifier.isPrivate(constructors[0].getModifiers()));
    }

    // Checks that generated account numbers stay within the documented ten-digit bounds.
    @Test
    void nextReturnsTenDigitAccountNumbers() {
        for (int i = 0; i < 100; i++) {
            long accountNumber = AccountNumberGenerator.next();

            assertTrue(accountNumber >= AccountNumberGenerator.LOWER_BOUND);
            assertTrue(accountNumber <= AccountNumberGenerator.UPPER_BOUND);
            assertEquals(AccountNumberGenerator.NUM_DIGITS, Long.toString(accountNumber).length());
        }
    }
}

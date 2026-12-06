package com.banking;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.banking.utility.InputUtility;

/**
 * AI-generated test suite for {@link InputUtility}
 *
 * This one required some investigation because I didn't know before
 * how, or if, user input could be mimicked and system output
 * could be captured programmatically. I used this series
 * of prompts on Plan/Ask mode before any code was generated:
 *
 * Look at InputUtility.java and how it's used in Main.java. Is there any
 * way to effectively test this kinda of class? Can you mock user input while testing Java?
 *
 * ---
 *
 * Using the method of creating a Scanner object from a StringReader, how many of
 * InputUtility's public methods could be tested?
 *
 * ---
 *
 * The model recommended passing a StringReader to the Scanner object which all
 * input-gathering InputUtility methods require to simulate user input(s). It also
 * stated that System.out could be captured for print-based methods. Thus, I
 * gave it the following prompt--in a new session--to generate this suite:
 * 
 * Implement a test suite for InputUtility.java in the existing InputUtilityTest.java.
 * 
 * For input-based methods:
 *      1) Simulate user input by passing a Scanner constructed with a StringReader 
 *      object containing the input to be tested
 *     
 *      2) Ensure that conditional inputs only get the first value that satisfies 
 *      said condition; e.g., "getPositiveInt" continues until an integer greater 
 *      than 0 is received
 *      
 *      3) Verify that any given error message is printed on invalid input
 * 
 * For output-based methods:
 *      1) Verify that the expected output is received. You do not need to manually 
 *      check that, say, "printTable" is the exact format it should be--only check 
 *      that the given headers and row values were printed.
 * 
 * For all methods:
 *      1) Verify that illegal arguments throw the expected exception such as a 
 *      column mismatch in "printTable" throwing IllegalArgumentException. 
 *     
 *      2) Tests must be unit tests. As such, only verify the smallest portion 
 *      of functionality possible.
 *     
 *      3) Include brief explainatory comments wherever necessary but don't overcomment.
 *     
 *      4) Add comments above the test method briefly explaining the case(s) it's 
 *      verifying, and include 2 newlines between methods
 * 
 * Do not edit any files outside of InputUtilityTest.java. 
 * If you create any private utility methods, add a brief comment at their 
 * definition explaining their purpose.
 */
public class InputUtilityTest {

    // Checks that clearScreen emits its terminal-clear sequence.
    @Test
    void clearScreenPrintsTerminalClearSequence() {
        String output = captureOutput(InputUtility::clearScreen);

        assertTrue(output.contains("\033[H\033[2J"));
    }
    

    // Checks that conditional input skips malformed and nonmatching values, reporting both errors.
    @Test
    void getConditionalInputContinuesUntilPredicateMatches() {
        String output = captureOutput(() -> {
            try (Scanner scanner = scanner("not-an-int\n0\n5\n8\n")) {
                assertEquals(5, InputUtility.getConditionalInput(
                        scanner, value -> value != null && value > 0, Integer.class, false, "Invalid value"));
            }
        });

        assertEquals(2, occurrences(output, "Invalid value"));
    }


    // Checks that empty strings are rejected before returning a non-empty value.
    @Test
    void getNonEmptyStringRejectsEmptyInput() {
        String output = captureOutput(() -> {
            try (Scanner scanner = scanner("\nhello\n")) {
                assertEquals("hello", InputUtility.getNonEmptyString(scanner, false));
            }
        });

        assertTrue(output.contains("Invalid String; cannot be empty"));
    }


    // Checks that getPositiveInt returns the first positive integer and reports invalid values.
    @Test
    void getPositiveIntReturnsFirstPositiveInteger() {
        String output = captureOutput(() -> {
            try (Scanner scanner = scanner("-2\n3\n7\n")) {
                assertEquals(3, InputUtility.getPositiveInt(scanner, false));
            }
        });

        assertTrue(output.contains("Invalid integer; must be greater than 0"));
    }


    // Checks that getPositiveLong skips zero and returns the first positive long.
    @Test
    void getPositiveLongReturnsFirstPositiveLong() {
        String output = captureOutput(() -> {
            try (Scanner scanner = scanner("0\n12\n15\n")) {
                assertEquals(12L, InputUtility.getPositiveLong(scanner, false));
            }
        });

        assertTrue(output.contains("Invalid long; must be greater than 0"));
    }


    // Checks list selection, including retrying after an out-of-range menu choice.
    @Test
    void selectFromListReturnsSelectedItem() {
        AtomicInteger selected = new AtomicInteger();
        String output = captureOutput(() -> {
            try (Scanner scanner = scanner("0\n2\n")) {
                selected.set(List.of("first", "second").indexOf(
                        InputUtility.selectFromList(scanner, List.of("first", "second"))));
            }
        });

        assertEquals(1, selected.get());
        assertTrue(output.contains("first"));
        assertTrue(output.contains("second"));
        assertTrue(output.contains("Invalid choice"));
    }


    // Checks that a custom mapper is used to display list items and an empty list returns null.
    @Test
    void selectFromListUsesMapperAndHandlesEmptyList() {
        AtomicInteger selected = new AtomicInteger();
        String output = captureOutput(() -> {
            try (Scanner scanner = scanner("1\n")) {
                selected.set(List.of("account").indexOf(
                        InputUtility.selectFromList(scanner, List.of("account"), value -> "Mapped " + value)));
                assertNull(InputUtility.selectFromList(scanner, List.of()));
            }
        });

        assertEquals(0, selected.get());
        assertTrue(output.contains("Mapped account"));
    }


    // Checks menu selection returns the selected one-based option and prints the options.
    @Test
    void selectMenuOptionPrintsOptionsAndReturnsSelection() {
        AtomicInteger selection = new AtomicInteger();
        String output = captureOutput(() -> {
            try (Scanner scanner = scanner("2\n")) {
                selection.set(InputUtility.selectMenuOption(scanner, List.of("Savings", "Checking")));
            }
        });

        assertEquals(2, selection.get());
        assertTrue(output.contains("Savings"));
        assertTrue(output.contains("Checking"));
    }


    // Checks that the table output includes headers and row values.
    @Test
    void printTableWithUniformColumnWidthPrintsHeadersAndRows() {
        String output = captureOutput(() -> InputUtility.printTable(
                List.of("Name", "Balance"),
                List.of(List.of("Ada", 100)),
                10));

        assertTrue(output.contains("Name"));
        assertTrue(output.contains("Balance"));
        assertTrue(output.contains("Ada"));
        assertTrue(output.contains("100"));
    }


    // Checks per-column widths and rejects a row whose column count differs from the headers.
    @Test
    void printTableWithColumnWidthsPrintsValuesAndRejectsMismatchedRow() {
        String output = captureOutput(() -> InputUtility.printTable(
                List.of("Name", "Balance"),
                List.of(List.of("Grace", 200)),
                List.of(8, 8)));

        assertTrue(output.contains("Grace"));
        assertTrue(output.contains("200"));
        captureOutput(() -> {
            assertThrows(IllegalArgumentException.class, () -> InputUtility.printTable(
                    List.of("Name", "Balance"),
                    List.of(List.of("Grace")),
                    List.of(8, 8)));
            assertThrows(IllegalArgumentException.class, () -> InputUtility.printTable(
                    List.of("Name", "Balance"),
                    List.of(),
                    List.of(8)));
            assertThrows(IllegalArgumentException.class, () -> InputUtility.printTable(
                    List.of(),
                    List.of(),
                    8));
        });
    }


    // Checks that selection methods reject a missing Scanner.
    @Test
    void selectionMethodsRejectNullScanner() {
        assertThrows(NullPointerException.class,
                () -> InputUtility.selectFromList(null, List.of("item")));
        assertThrows(NullPointerException.class,
                () -> InputUtility.selectMenuOption(null, List.of("item")));
    }


    // Checks both enumerated-list overloads include their item labels.
    @Test
    void printEnumeratedListPrintsItems() {
        String output = captureOutput(() -> {
            InputUtility.printEnumeratedList(List.of("Savings", "Checking"));
            InputUtility.printEnumeratedList(List.of(1, 2), number -> "Account " + number);
        });

        assertTrue(output.contains("Savings"));
        assertTrue(output.contains("Checking"));
        assertTrue(output.contains("Account 1"));
        assertTrue(output.contains("Account 2"));
    }


    // Creates the StringReader-backed scanner used to simulate console input.
    private static Scanner scanner(String input) {
        return new Scanner(new StringReader(input));
    }

    // Captures standard output for assertions while restoring the original stream afterward.
    private static String captureOutput(Runnable action) {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PrintStream capturedOut = new PrintStream(output)) {
            System.setOut(capturedOut);
            action.run();
        } finally {
            System.setOut(originalOut);
        }
        return output.toString();
    }

    // Counts occurrences of a message in captured console output.
    private static int occurrences(String output, String message) {
        return (output.length() - output.replace(message, "").length()) / message.length();
    }
}

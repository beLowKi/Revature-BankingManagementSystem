package com.banking;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.banking.enums.AccountType;
import com.banking.enums.TransactionType;
import com.banking.model.Account;
import com.banking.model.Customer;
import com.banking.model.Transaction;
import com.banking.model.TransactionSummary;
import com.banking.utility.InputUtilityTest;

/**
 * AI-generated test suite for {@link Main}.
 * 
 * The prompt used followed the conversation which created
 * {@link InputUtilityTest} because they're similarly IO-based:
 * 
 * Use the same methodology we've discussed, finished the
 * implementation of MainTest.java.
 * 
 * ---
 * 
 * A bug was discovered that the suite didn't uncover. In "createAccount", 
 * the check verifying that a Customer existed for the given customer ID
 * used the expression "Optional<Customer> == null" rather than using
 * Optional.isEmpty. Scan Main.java for similar bugs, and add test cases
 * verifying that such scenarios are handled gracefully; i.e., the program
 * doesn't crash. 
 * 
 */
public class MainTest {

    // Checks that selecting Exit ends the menu and prints the exit message.
    @Test
    void mainExitsWhenExitOptionIsSelected() throws Exception {
        MainRun run = runMain("10\n", backend -> {});

        assertTrue(run.output.contains("BANKING MANAGEMENT SYSTEM"));
        assertTrue(run.output.contains("Exiting Program"));
    }


    // Checks that the create-customer menu option passes the entered details to the backend.
    @Test
    void mainCreatesCustomerFromEnteredDetails() throws Exception {
        MainRun run = runMain("1\nAda Lovelace\nada@example.test\n555-0101\n\n10\n", backend -> {});
        ArgumentCaptor<Customer> customer = ArgumentCaptor.forClass(Customer.class);

        verify(run.backend).createCustomer(customer.capture());
        assertEquals("Ada Lovelace", customer.getValue().getName());
        assertEquals("ada@example.test", customer.getValue().getEmail());
        assertEquals("555-0101", customer.getValue().getPhone());
    }


    // Checks that the create-account option validates the customer and submits the selected type.
    @Test
    void mainCreatesAccountForSelectedCustomer() throws Exception {
        MainRun run = runMain("2\n42\nSAVINGS\n\n10\n", backend ->
                when(backend.getCustomer(42)).thenReturn(Optional.of(
                        new Customer(42, "Ada Lovelace", "ada@example.test", "555-0101"))));
        ArgumentCaptor<Account> account = ArgumentCaptor.forClass(Account.class);

        verify(run.backend).createAccount(account.capture());
        assertEquals(42, account.getValue().getCustomerId());
        assertEquals(AccountType.SAVINGS, account.getValue().getAccountType());
        assertTrue(run.output.contains("Successfully created new SAVINGS Account#"));
    }


    // Checks that an empty customer lookup stops account creation without ending the menu.
    @Test
    void mainHandlesMissingCustomerWhenCreatingAccount() throws Exception {
        MainRun run = runMain("2\n42\n\n10\n", backend ->
                when(backend.getCustomer(42)).thenReturn(Optional.empty()));

        assertTrue(run.output.contains("Customer with ID 42 not found"));
        assertTrue(run.output.contains("Exiting Program"));
        assertFalse(run.output.contains("Enter account type"));
        verify(run.backend, Mockito.never()).createAccount(Mockito.any(Account.class));
    }


    // Checks that the customer-details option prints the returned customer's information.
    @Test
    void mainDisplaysCustomerDetails() throws Exception {
        MainRun run = runMain("3\n42\n\n10\n", backend ->
                when(backend.getCustomer(42)).thenReturn(Optional.of(
                        new Customer(42, "Ada Lovelace", "ada@example.test", "555-0101"))));

        assertTrue(run.output.contains("Ada Lovelace"));
        assertTrue(run.output.contains("ada@example.test"));
        assertTrue(run.output.contains("555-0101"));
    }


    // Checks that an empty customer lookup in the details option is handled without crashing.
    @Test
    void mainHandlesMissingCustomerDetails() throws Exception {
        MainRun run = runMain("3\n42\n\n10\n", backend ->
                when(backend.getCustomer(42)).thenReturn(Optional.empty()));

        assertTrue(run.output.contains("No Customer with ID 42 found"));
        assertTrue(run.output.contains("Exiting Program"));
    }


    // Checks that the deposit option selects an account number and submits the entered amount.
    @Test
    void mainMakesDepositToSelectedAccount() throws Exception {
        MainRun run = runMain("4\n2\n12345\n25.50\n\n10\n", backend -> {});

        verify(run.backend).deposit(12345L, 25.50);
        assertTrue(run.output.contains("Deposit successful"));
    }


    // Checks that the withdrawal option selects an account number and submits the entered amount.
    @Test
    void mainMakesWithdrawalFromSelectedAccount() throws Exception {
        MainRun run = runMain("5\n2\n12345\n10\n\n10\n", backend -> {});

        verify(run.backend).withdraw(12345L, 10.0);
        assertTrue(run.output.contains("Withdrawal successful"));
    }


    // Checks that the balance option prints the selected account's balance.
    @Test
    void mainDisplaysSelectedAccountBalance() throws Exception {
        Account account = new Account(
                12345L, 42, AccountType.CURRENT, 75.25, Date.valueOf(LocalDate.of(2025, 1, 1)));
        MainRun run = runMain("6\n2\n12345\n\n10\n", backend ->
                when(backend.getAccount(12345L)).thenReturn(Optional.of(account)));

        assertTrue(run.output.contains("12345"));
        assertTrue(run.output.contains("CURRENT"));
        assertTrue(run.output.contains("$75.25"));
    }


    // Checks that an empty account lookup is reported and the menu remains usable.
    @Test
    void mainHandlesMissingAccountWhenCheckingBalance() throws Exception {
        MainRun run = runMain("6\n2\n12345\n\n10\n", backend ->
                when(backend.getAccount(12345L)).thenReturn(Optional.empty()));

        assertTrue(run.output.contains("No account(s) found"));
        assertTrue(run.output.contains("Exiting Program"));
    }


    // Checks that customer-based account selection handles an empty customer lookup.
    @Test
    void mainHandlesMissingCustomerWhenSelectingCustomerAccount() throws Exception {
        MainRun run = runMain("6\n1\n42\n\n10\n", backend ->
                when(backend.getCustomer(42)).thenReturn(Optional.empty()));

        assertTrue(run.output.contains("Customer of ID 42 not found"));
        assertTrue(run.output.contains("Exiting Program"));
    }


    // Checks that the transfer option submits the selected source, destination, and amount.
    @Test
    void mainTransfersBetweenSelectedAccounts() throws Exception {
        MainRun run = runMain("7\n2\n111\n222\n15.75\n\n10\n", backend -> {});

        verify(run.backend).transfer(111L, 222L, 15.75);
        assertTrue(run.output.contains("Transaction successful"));
    }


    // Checks that the history option prints transactions returned for the selected account.
    @Test
    void mainDisplaysTransactionHistory() throws Exception {
        Transaction transaction = new Transaction(
                7, 12345L, TransactionType.DEPOSIT, 20.0, "deposit-reference",
                Timestamp.valueOf("2025-01-01 12:00:00"));
        MainRun run = runMain("8\n2\n12345\n\n10\n", backend ->
                when(backend.getTransactionHistory(12345L)).thenReturn(List.of(transaction)));

        assertTrue(run.output.contains("deposit-reference"));
        assertTrue(run.output.contains("DEPOSIT"));
        assertTrue(run.output.contains("20.0"));
    }


    // Checks that transaction-summary lookup by ID prints the returned summary.
    @Test
    void mainDisplaysTransactionSummaryById() throws Exception {
        TransactionSummary summary = new TransactionSummary(
                7, 12345L, null, null, 20.0, TransactionType.DEPOSIT,
                "deposit-reference", Timestamp.valueOf("2025-01-01 12:00:00"));
        MainRun run = runMain("9\n1\n7\n\n10\n", backend ->
                when(backend.getTransactionSummary(7)).thenReturn(Optional.of(summary)));

        assertTrue(run.output.contains("12345"));
        assertTrue(run.output.contains("deposit-reference"));
        assertTrue(run.output.contains("DEPOSIT"));
    }


    // Checks that a missing transaction summary is reported without terminating the menu.
    @Test
    void mainHandlesMissingTransactionSummary() throws Exception {
        MainRun run = runMain("9\n1\n7\n\n10\n", backend ->
                when(backend.getTransactionSummary(7)).thenReturn(Optional.empty()));

        assertTrue(run.output.contains("No transaction found"));
        assertTrue(run.output.contains("Exiting Program"));
    }


    // Runs Main with simulated console input and a mocked singleton backend, capturing its output.
    private static MainRun runMain(String input, BackendSetup backendSetup) throws Exception {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        BankOperations backend = Mockito.mock(BankOperations.class);

        try (MockedStatic<BankOperations> singleton = Mockito.mockStatic(BankOperations.class);
                PrintStream capturedOut = new PrintStream(output)) {
            singleton.when(BankOperations::getInstance).thenReturn(backend);
            backendSetup.configure(backend);
            System.setIn(inputStream(input));
            System.setOut(capturedOut);
            Main.main(new String[0]);
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }

        return new MainRun(backend, output.toString());
    }


    // Adapts a StringReader to System.in so Main can consume simulated input.
    private static InputStream inputStream(String input) {
        StringReader reader = new StringReader(input);
        return new InputStream() {
            @Override
            public int read() throws IOException {
                return reader.read();
            }
        };
    }


    // Allows each test to stub backend methods that declare checked exceptions.
    @FunctionalInterface
    private interface BackendSetup {
        void configure(BankOperations backend) throws Exception;
    }


    // Holds the backend mock and captured output produced by one Main invocation.
    private static final class MainRun {
        private final BankOperations backend;
        private final String output;

        private MainRun(BankOperations backend, String output) {
            this.backend = backend;
            this.output = output;
        }
    }
}

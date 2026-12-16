package com.banking;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.AfterAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import com.banking.database.DbConnection;
import com.banking.enums.AccountType;
import com.banking.enums.TransactionType;
import com.banking.exception.BackendException;
import com.banking.exception.InsufficientBalanceException;
import com.banking.exception.InvalidAccountException;
import com.banking.exception.SelfTransferException;
import com.banking.model.Account;
import com.banking.model.Customer;
import com.banking.model.Transaction;
import com.banking.model.TransactionSummary;

/**
 * AI-generated test suite for {@link BankOperations}
 * 
 * Prompts used:
 * 
 * You are creating a test suite for the backend service BankOperations 
 * which implements the interface BankingOperations. It exposes CRUD features 
 * to support a CLI for a banking application. During production, it connects 
 * to a MySQL database, but during testing it should be connecting to an 
 * in-memory H2 database as per the mocked DbConnection class. 
 * Create tests verifying these requirements:
 * 
 * 1) It is a singleton class
 * 
 * 2) On first instantiation, it initiliazes its database with tables for the 
 * classes Customer, Account, and Transaction and a view for the class 
 * TransactionSummary
 * 
 * 3) For implemented BankingOperations method
 * 		1) Verify that the expected Exception is thrown for illegal 
 * 		states/arguments; e.g., a NullPointerException when given a null 
 * 		Object or InvalidAccountException when attempting to deposit into a 
 * 		non-existant Account.
 * 		
 * 		2) Verify that the correct row(s) are returned after calling READ 
 * 		methods like "getCustomer" with valid arguments.
 * 		
 * 		3) Verify that reads which do not find anything--e.g., calling 
 * 		"getAccountsOf" for a Customer that does exist but has no 
 * 		Account--return either an empty Optional, if reading a single row, 
 * 		or an empty list
 * 		
 * 		4) Verify that writes and updates have the expected consequence in the database. This includes, but is not limited to, "createCustomer" inserting a new row to the Customer table, "deposit" incrementing the "balance" of the target Account, and "transfer" decrementing the "balance" of the first Account and incrementing the second's "balance" by the same amount.
 * 		
 * 		5) Verify that deposits, withdrawals, and transfers also result in new 
 * 		and correct Transaction record(s). Deposits and withdrawals must 
 * 		only insert 1 row, and transfers must add a row for each affected 
 * 		account accordingly.
 * 
 * Do not update any files outside of BankOperationsTest.java. Include comments 
 * explaining important steps/processes, but don't over-comment.
 * 
 * ---
 * 
 * Add comments to non-Test methods explaining their purpose
 * 
 * --- 
 * 
 * Split up the test methods such that each one is only testing 1 thing. 
 * For example, "createAndReadCustomerAndAccount" should be split into 
 * "createCustomer", "readCustomer", "readCustomerThrowsOnNegativeId", 
 * "readCustomerThrowsOnZeroId", etc. They should be unit tests, so they 
 * must only test the smallest possible functionality.
 * 
 * ---
 * 
 * Add brief comments to test methods explaining the case(s) they're
 * verifying. Also put 2 newlines between each method.
 * 
 * ---
 * 
 * BankOperations.java has been updated such that it generates Account numbers 
 * internally rather than allowing the database to auto increment on its own. 
 * This change, and some others, has caused some test  to no longer work. 
 * Identify which the failing tests and fix them to work within the new implementation. 
 * Explain each change you made including a brief summary on why the test fails now.
 * 
 * ---
 * 
 * Create a test logback configuration that silences any attempted logs by BankOperations during testing.
 * 
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class BankOperationsTest {

	private static final String JDBC_URL_KEY = "jdbc.url";
	private static final String JDBC_USERNAME_KEY = "jdbc.username";
	private static final String JDBC_DRIVER_KEY = "jdbc.driverClassName";
	private static final String JDBC_PASSWORD_KEY = "jdbc.password";

	private Properties dbProperties;
	private Connection keepDatabaseAlive;
	private MockedStatic<DbConnection> dbConnectionMock;
	private BankOperations backend;

	// Load the H2 test settings, mock database access, and initialize the singleton schema once.
	@BeforeAll
	void setup() throws IOException, ClassNotFoundException, SQLException, BackendException {
		dbProperties = new Properties();
		try (InputStream properties = ClassLoader.getSystemClassLoader()
				.getResourceAsStream("test-db.properties")) {
			if (properties == null) {
				throw new IOException("test-db.properties was not found");
			}
			dbProperties.load(properties);
		}
		Class.forName(dbProperties.getProperty(JDBC_DRIVER_KEY));

		// Keep the in-memory H2 database alive while 
		// operations open and close connections.
		keepDatabaseAlive = openConnection();
		dbConnectionMock = Mockito.mockStatic(DbConnection.class);
		dbConnectionMock.when(DbConnection::get).thenAnswer(invocation -> openOperationConnection());

		// The singleton's first construction runs the database schema initialization.
		backend = BankOperations.getInstance();
	}


	// Restore static database behavior and release the connection keeping H2 alive.
	@AfterAll
	void tearDown() throws SQLException {
		if (dbConnectionMock != null) {
			dbConnectionMock.close();
		}
		if (keepDatabaseAlive != null) {
			keepDatabaseAlive.close();
		}
	}


	// Remove test rows in foreign-key order so each test starts with empty tables.
	@BeforeEach
	void clearDatabase() throws SQLException {
		try (
			Connection connection = openConnection();
			PreparedStatement transactions = connection.prepareStatement("DELETE FROM transactions");
			PreparedStatement accounts = connection.prepareStatement("DELETE FROM accounts");
			PreparedStatement customers = connection.prepareStatement("DELETE FROM customers");
		) {
			transactions.executeUpdate();
			accounts.executeUpdate();
			customers.executeUpdate();
		}
	}


	// Confirms repeated singleton lookups return the same instance.
	@Test
	void singletonReturnsSameInstance() throws BackendException {
		assertTrue(backend == BankOperations.getInstance());
	}


	// Checks initialization creates the customer table.
	@Test
	void initializesCustomersTable() throws SQLException {
		try (Connection connection = openConnection()) {
			assertTrue(hasObject(connection, "CUSTOMERS", "TABLE"));
		}
	}


	// Checks initialization creates the account table.
	@Test
	void initializesAccountsTable() throws SQLException {
		try (Connection connection = openConnection()) {
			assertTrue(hasObject(connection, "ACCOUNTS", "TABLE"));
		}
	}


	// Checks initialization creates the transaction table.
	@Test
	void initializesTransactionsTable() throws SQLException {
		try (Connection connection = openConnection()) {
			assertTrue(hasObject(connection, "TRANSACTIONS", "TABLE"));
		}
	}


	// Checks initialization creates the transaction summary view.
	@Test
	void initializesTransactionSummaryView() throws SQLException {
		try (Connection connection = openConnection()) {
			assertTrue(hasObject(connection, "VW_TRANSACTION_SUMMARIES", "VIEW"));
		}
	}


	// Verifies customer creation inserts a database row.
	@Test
	void createCustomerInsertsRow() throws Exception {
		Customer customer = new Customer("Ada Lovelace", "ada@example.test", "555-0101");
		backend.createCustomer(customer);

		assertTrue(customerExistsByEmail(customer.getEmail()));
	}


	// Verifies customer lookup returns the matching customer data.
	@Test
	void getCustomerReturnsMatchingRow() throws Exception {
		Customer expected = createCustomer();

		Customer actual = backend.getCustomer(expected.getId()).orElseThrow();

		assertEquals(expected.getName(), actual.getName());
		assertEquals(expected.getEmail(), actual.getEmail());
		assertEquals(expected.getPhone(), actual.getPhone());
	}


	// Checks a negative customer ID returns no customer.
	@Test
	void getCustomerReturnsEmptyForNegativeId() throws BackendException {
		assertTrue(backend.getCustomer(-1).isEmpty());
	}


	// Checks a zero customer ID returns no customer.
	@Test
	void getCustomerReturnsEmptyForZeroId() throws BackendException {
		assertTrue(backend.getCustomer(0).isEmpty());
	}


	// Checks an unknown customer ID returns no customer.
	@Test
	void getCustomerReturnsEmptyForUnknownId() throws BackendException {
		assertTrue(backend.getCustomer(Integer.MAX_VALUE).isEmpty());
	}


	// Verifies account creation returns a generated account number.
	@Test
	void createAccountReturnsGeneratedNumber() throws Exception {
		Customer customer = createCustomer();
		long accountNumber = backend.createAccount(new Account(customer.getId(), AccountType.SAVINGS, 0));

		assertTrue(accountNumber > 0);
	}


	// Checks account creation rejects an account with an initial balance.
	@Test
	void createAccountRejectsNonZeroInitialBalance() throws Exception {
		Customer customer = createCustomer();

		assertThrows(InvalidAccountException.class,
				() -> backend.createAccount(new Account(customer.getId(), AccountType.SAVINGS, 1)));
	}


	// Verifies account creation inserts a database row.
	@Test
	void createAccountInsertsRow() throws Exception {
		Account account = createAccount(createCustomer(), 125.50);

		assertTrue(accountExists(account.getNumber()));
	}


	// Verifies account lookup returns the matching account data.
	@Test
	void getAccountReturnsMatchingRow() throws Exception {
		Account expected = createAccount(createCustomer(), 125.50);

		Account actual = backend.getAccount(expected.getNumber()).orElseThrow();

		assertEquals(expected.getNumber(), actual.getNumber());
		assertEquals(expected.getCustomerId(), actual.getCustomerId());
		assertEquals(expected.getAccountType(), actual.getAccountType());
		assertEquals(expected.getBalance(), actual.getBalance(), 0.001);
	}


	// Checks a negative account number returns no account.
	@Test
	void getAccountReturnsEmptyForNegativeNumber() throws BackendException {
		assertTrue(backend.getAccount(-1).isEmpty());
	}


	// Checks a zero account number returns no account.
	@Test
	void getAccountReturnsEmptyForZeroNumber() throws BackendException {
		assertTrue(backend.getAccount(0).isEmpty());
	}


	// Checks an unknown account number returns no account.
	@Test
	void getAccountReturnsEmptyForUnknownNumber() throws BackendException {
		assertTrue(backend.getAccount(Long.MAX_VALUE).isEmpty());
	}


	// Verifies lookup by customer ID returns that customer’s account.
	@Test
	void getAccountsOfCustomerReturnsMatchingAccount() throws Exception {
		Account account = createAccount(createCustomer(), 125.50);

		List<Account> accounts = backend.getAccountsOf(account.getCustomerId());

		assertEquals(1, accounts.size());
		assertEquals(account.getNumber(), accounts.get(0).getNumber());
	}


	// Verifies lookup by customer object returns its account.
	@Test
	void getAccountsOfCustomerObjectReturnsMatchingAccount() throws Exception {
		Account account = createAccount(createCustomer(), 125.50);
		Customer customer = new Customer(account.getCustomerId(), "Test", "test@example.test", "555-0111");

		List<Account> accounts = backend.getAccountsOf(customer);

		assertEquals(1, accounts.size());
		assertEquals(account.getNumber(), accounts.get(0).getNumber());
	}


	// Checks a customer without accounts gets an empty list.
	@Test
	void getAccountsOfCustomerReturnsEmptyListWhenNoAccountsExist() throws Exception {
		Customer customer = createCustomer();

		assertTrue(backend.getAccountsOf(customer.getId()).isEmpty());
	}


	// Checks customer creation rejects a null customer.
	@Test
	void createCustomerRejectsNull() {
		assertThrows(NullPointerException.class, () -> backend.createCustomer(null));
	}


	// Checks account creation rejects a null account.
	@Test
	void createAccountRejectsNull() {
		assertThrows(NullPointerException.class, () -> backend.createAccount(null));
	}


	// Checks account lookup rejects a null customer object.
	@Test
	void getAccountsOfCustomerObjectRejectsNull() {
		assertThrows(NullPointerException.class, () -> backend.getAccountsOf((Customer) null));
	}


	// Checks account lookup rejects a zero customer ID.
	@Test
	void getAccountsOfRejectsZeroId() {
		assertThrows(IllegalArgumentException.class, () -> backend.getAccountsOf(0));
	}


	// Checks account lookup rejects a negative customer ID.
	@Test
	void getAccountsOfRejectsNegativeId() {
		assertThrows(IllegalArgumentException.class, () -> backend.getAccountsOf(-1));
	}


	// Checks deposit rejects a null account object.
	@Test
	void depositWithAccountObjectRejectsNull() {
		assertThrows(NullPointerException.class, () -> backend.deposit((Account) null, 1));
	}


	// Checks withdrawal rejects a null account object.
	@Test
	void withdrawWithAccountObjectRejectsNull() {
		assertThrows(NullPointerException.class, () -> backend.withdraw((Account) null, 1));
	}


	// Checks transfer rejects a null source account.
	@Test
	void transferRejectsNullFromAccount() {
		assertThrows(NullPointerException.class, () -> backend.transfer((Account) null, new Account(), 1));
	}


	// Checks transfer rejects a null destination account.
	@Test
	void transferRejectsNullToAccount() throws Exception {
		Account from = createAccount(createCustomer(), 10);

		assertThrows(NullPointerException.class, () -> backend.transfer(from, null, 1));
	}


	// Checks Account-object operations reject non-positive account numbers.
	@Test
	void depositWithAccountObjectRejectsNegativeAccountNumber() {
		Account account = new Account(-1, 1, AccountType.CURRENT, 0, null);

		assertThrows(IllegalArgumentException.class, () -> backend.deposit(account, 1));
	}


	@Test
	void withdrawWithAccountObjectRejectsNegativeAccountNumber() {
		Account account = new Account(-1, 1, AccountType.CURRENT, 0, null);

		assertThrows(IllegalArgumentException.class, () -> backend.withdraw(account, 1));
	}


	@Test
	void transferWithAccountObjectsRejectsNegativeSourceAccountNumber() {
		Account from = new Account(-1, 1, AccountType.CURRENT, 0, null);
		Account to = new Account(2, 1, AccountType.CURRENT, 0, null);

		assertThrows(IllegalArgumentException.class, () -> backend.transfer(from, to, 1));
	}


	@Test
	void transferWithAccountObjectsRejectsNegativeDestinationAccountNumber() {
		Account from = new Account(1, 1, AccountType.CURRENT, 0, null);
		Account to = new Account(-1, 1, AccountType.CURRENT, 0, null);

		assertThrows(IllegalArgumentException.class, () -> backend.transfer(from, to, 1));
	}


	@Test
	void getTransactionHistoryWithAccountObjectRejectsNegativeAccountNumber() {
		Account account = new Account(-1, 1, AccountType.CURRENT, 0, null);

		assertThrows(IllegalArgumentException.class, () -> backend.getTransactionHistory(account));
	}


	// Checks deposit rejects a non-positive amount.
	@Test
	void depositRejectsNonPositiveAmount() {
		assertThrows(IllegalArgumentException.class, () -> backend.deposit(1, 0));
	}


	// Checks deposit rejects an invalid account number.
	@Test
	void depositRejectsInvalidAccountNumber() {
		assertThrows(IllegalArgumentException.class, () -> backend.deposit(0, 1));
	}


	// Checks withdrawal rejects a non-positive amount.
	@Test
	void withdrawRejectsNonPositiveAmount() {
		assertThrows(IllegalArgumentException.class, () -> backend.withdraw(1, -1));
	}


	// Checks withdrawal rejects an invalid account number.
	@Test
	void withdrawRejectsInvalidAccountNumber() {
		assertThrows(IllegalArgumentException.class, () -> backend.withdraw(0, 1));
	}


	// Checks transfer rejects a non-positive amount.
	@Test
	void transferRejectsNonPositiveAmount() {
		assertThrows(IllegalArgumentException.class, () -> backend.transfer(1, 2, 0));
	}


	// Checks transfer rejects an invalid source account number.
	@Test
	void transferRejectsInvalidSourceAccountNumber() {
		assertThrows(IllegalArgumentException.class, () -> backend.transfer(0, 2, 1));
	}


	// Checks transfer rejects an invalid destination account number.
	@Test
	void transferRejectsInvalidDestinationAccountNumber() {
		assertThrows(IllegalArgumentException.class, () -> backend.transfer(2, 0, 1));
	}
	
	
	// Checks transaction history rejects an invalid account number.
	@Test
	void getTransactionHistoryRejectsInvalidAccountNumber() {
		assertThrows(IllegalArgumentException.class, () -> backend.getTransactionHistory(0));
	}


	// Checks transaction history rejects a null account object.
	@Test
	void getTransactionHistoryWithAccountObjectRejectsNull() {
		assertThrows(NullPointerException.class, () -> backend.getTransactionHistory((Account) null));
	}


	// Checks Account-object operations reject non-positive amounts.
	@Test
	void depositWithAccountObjectRejectsNonPositiveAmount() throws Exception {
		Account account = createAccount(createCustomer(), 10);

		assertThrows(IllegalArgumentException.class, () -> backend.deposit(account, 0));
		assertThrows(IllegalArgumentException.class, () -> backend.deposit(account, -1));
	}


	@Test
	void withdrawWithAccountObjectRejectsNonPositiveAmount() throws Exception {
		Account account = createAccount(createCustomer(), 10);

		assertThrows(IllegalArgumentException.class, () -> backend.withdraw(account, 0));
		assertThrows(IllegalArgumentException.class, () -> backend.withdraw(account, -1));
	}


	@Test
	void transferWithAccountObjectsRejectsNonPositiveAmount() throws Exception {
		Customer customer = createCustomer();
		Account from = createAccount(customer, 10);
		Account to = createAccount(customer, 10);

		assertThrows(IllegalArgumentException.class, () -> backend.transfer(from, to, 0));
		assertThrows(IllegalArgumentException.class, () -> backend.transfer(from, to, -1));
	}


	// Checks transaction lookup rejects an invalid transaction ID.
	@Test
	void getTransactionRejectsInvalidId() {
		assertThrows(IllegalArgumentException.class, () -> backend.getTransaction(0));
	}


	// Checks transaction lookup rejects a null reference.
	@Test
	void getTransactionsRejectsNullReference() {
		assertThrows(NullPointerException.class, () -> backend.getTransactions(null));
	}


	// Checks summary lookup rejects an invalid transaction ID.
	@Test
	void getTransactionSummaryByIdRejectsInvalidId() {
		assertThrows(IllegalArgumentException.class, () -> backend.getTransactionSummary(0));
	}


	// Checks summary lookup rejects a null reference.
	@Test
	void getTransactionSummaryByReferenceRejectsNull() {
		assertThrows(NullPointerException.class, () -> backend.getTransactionSummary((String) null));
	}


	// Checks deposit rejects a nonexistent account.
	@Test
	void depositRejectsMissingAccount() {
		assertThrows(InvalidAccountException.class, () -> backend.deposit(Long.MAX_VALUE, 10));
	}


	// Checks withdrawal rejects a nonexistent account.
	@Test
	void withdrawRejectsMissingAccount() {
		assertThrows(InvalidAccountException.class, () -> backend.withdraw(Long.MAX_VALUE, 10));
	}


	// Checks the Account overloads reject account objects that are not persisted.
	@Test
	void depositWithAccountObjectRejectsMissingAccount() {
		Account account = new Account(Long.MAX_VALUE, 1, AccountType.CURRENT, 0, null);

		assertThrows(InvalidAccountException.class, () -> backend.deposit(account, 10));
	}


	@Test
	void withdrawWithAccountObjectRejectsMissingAccount() {
		Account account = new Account(Long.MAX_VALUE, 1, AccountType.CURRENT, 0, null);

		assertThrows(InvalidAccountException.class, () -> backend.withdraw(account, 10));
	}


	// Checks withdrawal rejects an amount exceeding the balance.
	@Test
	void withdrawRejectsInsufficientBalance() throws Exception {
		Account account = createAccount(createCustomer(), 20);

		assertThrows(InsufficientBalanceException.class,
				() -> backend.withdraw(account.getNumber(), 20.01));
	}


	// Checks Account-object withdrawals and transfers reject insufficient funds.
	@Test
	void withdrawWithAccountObjectRejectsInsufficientBalance() throws Exception {
		Account account = createAccount(createCustomer(), 20);

		assertThrows(InsufficientBalanceException.class, () -> backend.withdraw(account, 20.01));
	}


	@Test
	void transferWithAccountObjectsRejectsInsufficientBalance() throws Exception {
		Customer customer = createCustomer();
		Account from = createAccount(customer, 20);
		Account to = createAccount(customer, 10);

		assertThrows(InsufficientBalanceException.class, () -> backend.transfer(from, to, 20.01));
		assertEquals(20, backend.getAccount(from.getNumber()).orElseThrow().getBalance(), 0.001);
		assertEquals(10, backend.getAccount(to.getNumber()).orElseThrow().getBalance(), 0.001);
		assertTrue(backend.getTransactionHistory(from.getNumber()).isEmpty());
		assertTrue(backend.getTransactionHistory(to.getNumber()).isEmpty());
	}


	// Checks an account cannot transfer funds to itself.
	@Test
	void transferRejectsSelfTransfer() throws Exception {
		Account account = createAccount(createCustomer(), 20);

		assertThrows(SelfTransferException.class,
				() -> backend.transfer(account.getNumber(), account.getNumber(), 1));
	}


	// Checks a transfer rejects a nonexistent source account.
	@Test
	void transferRejectsMissingSourceAccount() throws Exception {
		Account to = createAccount(createCustomer(), 10);

		assertThrows(InvalidAccountException.class,
				() -> backend.transfer(Long.MAX_VALUE, to.getNumber(), 1));
		assertTrue(backend.getTransactionHistory(to.getNumber()).isEmpty());
	}


	// Checks a transfer rejects a nonexistent destination account without debiting the source.
	@Test
	void transferRejectsMissingDestinationAccount() throws Exception {
		Account from = createAccount(createCustomer(), 20);

		assertThrows(InvalidAccountException.class,
				() -> backend.transfer(from.getNumber(), Long.MAX_VALUE, 1));
		assertEquals(20, backend.getAccount(from.getNumber()).orElseThrow().getBalance(), 0.001);
		assertTrue(backend.getTransactionHistory(from.getNumber()).isEmpty());
	}


	@Test
	void transferWithAccountObjectsRejectsSelfTransfer() throws Exception {
		Account account = createAccount(createCustomer(), 20);

		assertThrows(SelfTransferException.class, () -> backend.transfer(account, account, 1));
	}


	// Verifies deposit increases the target account balance.
	@Test
	void depositIncreasesAccountBalance() throws Exception {
		Account account = createAccount(createCustomer(), 100);

		backend.deposit(account.getNumber(), 25.75);

		assertEquals(125.75, backend.getAccount(account.getNumber()).orElseThrow().getBalance(), 0.001);
	}


	// Verifies the Account overload updates the balance and records the deposit.
	@Test
	void depositWithAccountObjectUpdatesBalanceAndRecordsTransaction() throws Exception {
		Account account = createAccount(createCustomer(), 100);

		backend.deposit(account, 25.75);

		assertEquals(125.75, backend.getAccount(account.getNumber()).orElseThrow().getBalance(), 0.001);
		List<Transaction> history = backend.getTransactionHistory(account);
		assertEquals(1, history.size());
		assertEquals(TransactionType.DEPOSIT, history.get(0).getType());
		assertEquals(25.75, history.get(0).getAmount(), 0.001);
	}


	// Verifies deposit creates exactly one transaction row.
	@Test
	void depositCreatesExactlyOneTransaction() throws Exception {
		Account account = createAccount(createCustomer(), 100);

		backend.deposit(account.getNumber(), 25.75);

		assertEquals(1, backend.getTransactionHistory(account.getNumber()).size());
	}


	// Verifies the deposit transaction records the account, type, amount, and reference.
	@Test
	void depositTransactionHasExpectedDetails() throws Exception {
		Account account = createAccount(createCustomer(), 100);

		backend.deposit(account.getNumber(), 25.75);

		Transaction transaction = backend.getTransactionHistory(account.getNumber()).get(0);
		assertEquals(account.getNumber(), transaction.getAccountNumber());
		assertEquals(TransactionType.DEPOSIT, transaction.getType());
		assertEquals(25.75, transaction.getAmount(), 0.001);
		assertFalse(transaction.getReference().isBlank());
	}


	// Verifies withdrawal decreases the target account balance.
	@Test
	void withdrawDecreasesAccountBalance() throws Exception {
		Account account = createAccount(createCustomer(), 80);

		backend.withdraw(account.getNumber(), 30);

		assertEquals(50, backend.getAccount(account.getNumber()).orElseThrow().getBalance(), 0.001);
	}


	// Verifies the Account overload updates the balance and records the withdrawal.
	@Test
	void withdrawWithAccountObjectUpdatesBalanceAndRecordsTransaction() throws Exception {
		Account account = createAccount(createCustomer(), 80);

		backend.withdraw(account, 30);

		assertEquals(50, backend.getAccount(account.getNumber()).orElseThrow().getBalance(), 0.001);
		List<Transaction> history = backend.getTransactionHistory(account);
		assertEquals(1, history.size());
		assertEquals(TransactionType.WITHDRAWAL, history.get(0).getType());
		assertEquals(-30, history.get(0).getAmount(), 0.001);
	}


	// Verifies withdrawal creates exactly one transaction row.
	@Test
	void withdrawCreatesExactlyOneTransaction() throws Exception {
		Account account = createAccount(createCustomer(), 80);

		backend.withdraw(account.getNumber(), 30);

		assertEquals(1, backend.getTransactionHistory(account.getNumber()).size());
	}


	// Verifies the withdrawal transaction records the account, type, and signed amount.
	@Test
	void withdrawalTransactionHasExpectedDetails() throws Exception {
		Account account = createAccount(createCustomer(), 80);

		backend.withdraw(account.getNumber(), 30);

		Transaction transaction = backend.getTransactionHistory(account.getNumber()).get(0);
		assertEquals(account.getNumber(), transaction.getAccountNumber());
		assertEquals(TransactionType.WITHDRAWAL, transaction.getType());
		assertEquals(-30, transaction.getAmount(), 0.001);
	}


	// Checks a rejected withdrawal leaves the balance unchanged.
	@Test
	void failedWithdrawalLeavesAccountUnchanged() throws Exception {
		Account account = createAccount(createCustomer(), 20);

		assertThrows(InsufficientBalanceException.class,
				() -> backend.withdraw(account.getNumber(), 21));

		assertEquals(20, backend.getAccount(account.getNumber()).orElseThrow().getBalance(), 0.001);
	}


	// Checks a rejected withdrawal creates no transaction row.
	@Test
	void failedWithdrawalDoesNotCreateTransaction() throws Exception {
		Account account = createAccount(createCustomer(), 20);

		assertThrows(InsufficientBalanceException.class,
				() -> backend.withdraw(account.getNumber(), 21));

		assertTrue(backend.getTransactionHistory(account.getNumber()).isEmpty());
	}


	// Checks a rejected Account-object withdrawal leaves balance and history unchanged.
	@Test
	void failedWithdrawalWithAccountObjectLeavesAccountUnchanged() throws Exception {
		Account account = createAccount(createCustomer(), 20);

		assertThrows(InsufficientBalanceException.class, () -> backend.withdraw(account, 21));

		assertEquals(20, backend.getAccount(account.getNumber()).orElseThrow().getBalance(), 0.001);
		assertTrue(backend.getTransactionHistory(account).isEmpty());
	}


	// Verifies transfer decreases the source account balance.
	@Test
	void transferDecreasesSourceBalance() throws Exception {
		Customer customer = createCustomer();
		Account from = createAccount(customer, 100);
		Account to = createAccount(customer, 15);

		backend.transfer(from.getNumber(), to.getNumber(), 40);

		assertEquals(60, backend.getAccount(from.getNumber()).orElseThrow().getBalance(), 0.001);
	}


	// Verifies transfer increases the destination account balance.
	@Test
	void transferIncreasesDestinationBalance() throws Exception {
		Customer customer = createCustomer();
		Account from = createAccount(customer, 100);
		Account to = createAccount(customer, 15);

		backend.transfer(from.getNumber(), to.getNumber(), 40);

		assertEquals(55, backend.getAccount(to.getNumber()).orElseThrow().getBalance(), 0.001);
	}


	// Verifies the Account overload updates both balances and creates paired records.
	@Test
	void transferWithAccountObjectsUpdatesBalancesAndRecordsTransactions() throws Exception {
		Customer customer = createCustomer();
		Account from = createAccount(customer, 100);
		Account to = createAccount(customer, 15);

		backend.transfer(from, to, 40);

		assertEquals(60, backend.getAccount(from.getNumber()).orElseThrow().getBalance(), 0.001);
		assertEquals(55, backend.getAccount(to.getNumber()).orElseThrow().getBalance(), 0.001);
		List<Transaction> fromHistory = backend.getTransactionHistory(from);
		List<Transaction> toHistory = backend.getTransactionHistory(to);
		assertEquals(1, fromHistory.size());
		assertEquals(1, toHistory.size());
		assertEquals(TransactionType.TRANSFER, fromHistory.get(0).getType());
		assertEquals(TransactionType.TRANSFER, toHistory.get(0).getType());
		assertEquals(-40, fromHistory.get(0).getAmount(), 0.001);
		assertEquals(40, toHistory.get(0).getAmount(), 0.001);
		assertEquals(fromHistory.get(0).getReference(), toHistory.get(0).getReference());
	}


	// Verifies transfer creates one transaction for each affected account.
	@Test
	void transferCreatesOneTransactionForEachAccount() throws Exception {
		Customer customer = createCustomer();
		Account from = createAccount(customer, 100);
		Account to = createAccount(customer, 15);

		backend.transfer(from.getNumber(), to.getNumber(), 40);

		assertEquals(1, backend.getTransactionHistory(from.getNumber()).size());
		assertEquals(1, backend.getTransactionHistory(to.getNumber()).size());
	}


	// Verifies transfer records have opposite amounts and a shared reference.
	@Test
	void transferTransactionsHaveOppositeAmountsAndSharedReference() throws Exception {
		Customer customer = createCustomer();
		Account from = createAccount(customer, 100);
		Account to = createAccount(customer, 15);

		backend.transfer(from.getNumber(), to.getNumber(), 40);

		Transaction debit = backend.getTransactionHistory(from.getNumber()).get(0);
		Transaction credit = backend.getTransactionHistory(to.getNumber()).get(0);
		assertEquals(TransactionType.TRANSFER, debit.getType());
		assertEquals(TransactionType.TRANSFER, credit.getType());
		assertEquals(-40, debit.getAmount(), 0.001);
		assertEquals(40, credit.getAmount(), 0.001);
		assertEquals(debit.getReference(), credit.getReference());
	}


	// Verifies transaction lookup returns the matching transaction.
	@Test
	void getTransactionReturnsMatchingTransaction() throws Exception {
		Account account = createAccount(createCustomer(), 10);
		backend.deposit(account.getNumber(), 5);
		Transaction expected = backend.getTransactionHistory(account.getNumber()).get(0);

		Transaction actual = backend.getTransaction(expected.getId()).orElseThrow();

		assertEquals(expected.getId(), actual.getId());
		assertEquals(expected.getAccountNumber(), actual.getAccountNumber());
		assertEquals(expected.getType(), actual.getType());
		assertEquals(expected.getAmount(), actual.getAmount(), 0.001);
		assertEquals(expected.getReference(), actual.getReference());
	}


	// Checks an unknown transaction ID returns no transaction.
	@Test
	void getTransactionReturnsEmptyForUnknownId() throws BackendException {
		assertTrue(backend.getTransaction(Integer.MAX_VALUE).isEmpty());
	}


	// Verifies reference lookup returns its matching transaction.
	@Test
	void getTransactionsReturnsTransactionsMatchingReference() throws Exception {
		Account account = createAccount(createCustomer(), 10);
		backend.deposit(account.getNumber(), 5);
		String reference = backend.getTransactionHistory(account.getNumber()).get(0).getReference();

		List<Transaction> matchingTransactions = backend.getTransactions(reference);

		assertEquals(1, matchingTransactions.size());
		assertEquals(reference, matchingTransactions.get(0).getReference());
	}


	// Checks an account with no activity has empty history.
	@Test
	void getTransactionHistoryReturnsEmptyForAccountWithoutTransactions() throws Exception {
		Account account = createAccount(createCustomer(), 10);

		assertTrue(backend.getTransactionHistory(account.getNumber()).isEmpty());
	}


	// Checks history lookup for an unknown account is empty.
	@Test
	void getTransactionHistoryReturnsEmptyForUnknownAccount() throws BackendException {
		assertTrue(backend.getTransactionHistory(Long.MAX_VALUE).isEmpty());
	}


	// Verifies Account-object history lookup returns the matching transactions.
	@Test
	void getTransactionHistoryWithAccountObjectReturnsMatchingTransactions() throws Exception {
		Account account = createAccount(createCustomer(), 10);
		backend.deposit(account, 5);

		List<Transaction> history = backend.getTransactionHistory(account);

		assertEquals(1, history.size());
		assertEquals(account.getNumber(), history.get(0).getAccountNumber());
		assertEquals(TransactionType.DEPOSIT, history.get(0).getType());
		assertEquals(5, history.get(0).getAmount(), 0.001);
	}


	@Test
	void getTransactionHistoryWithAccountObjectReturnsEmptyForAccountWithoutTransactions() throws Exception {
		Account account = createAccount(createCustomer(), 10);

		assertTrue(backend.getTransactionHistory(account).isEmpty());
	}


	@Test
	void getTransactionHistoryWithAccountObjectReturnsEmptyForUnknownAccount() throws BackendException {
		Account account = new Account(Long.MAX_VALUE, 1, AccountType.CURRENT, 0, null);

		assertTrue(backend.getTransactionHistory(account).isEmpty());
	}


	// Verifies summary lookup by ID returns the matching summary.
	@Test
	void getTransactionSummaryByIdReturnsMatchingSummary() throws Exception {
		Account account = createAccount(createCustomer(), 10);
		backend.deposit(account.getNumber(), 5);
		Transaction transaction = backend.getTransactionHistory(account.getNumber()).get(0);

		TransactionSummary summary = backend.getTransactionSummary(transaction.getId()).orElseThrow();

		assertEquals(transaction.getId(), summary.getFromTransactionId());
		assertEquals(account.getNumber(), summary.getFromAccountNumber());
		assertEquals(5, summary.getAmount(), 0.001);
		assertEquals(TransactionType.DEPOSIT, summary.getType());
	}


	// Verifies an ID lookup maps both sides of a transfer summary.
	@Test
	void getTransactionSummaryByIdReturnsTransferSummary() throws Exception {
		Customer customer = createCustomer();
		Account from = createAccount(customer, 100);
		Account to = createAccount(customer, 25);
		backend.transfer(from.getNumber(), to.getNumber(), 30);
		Transaction debit = backend.getTransactionHistory(from.getNumber()).get(0);
		Transaction credit = backend.getTransactionHistory(to.getNumber()).get(0);

		TransactionSummary summary = backend.getTransactionSummary(debit.getId()).orElseThrow();

		assertEquals(debit.getId(), summary.getFromTransactionId());
		assertEquals(from.getNumber(), summary.getFromAccountNumber());
		assertEquals(credit.getId(), summary.getToTransactionId().orElseThrow());
		assertEquals(to.getNumber(), summary.getToAccountNumber().orElseThrow());
		assertEquals(30, summary.getAmount(), 0.001);
		assertEquals(TransactionType.TRANSFER, summary.getType());
		assertEquals(debit.getReference(), summary.getReference());
	}


	// Checks an unknown transaction ID has no summary.
	@Test
	void getTransactionSummaryByIdReturnsEmptyForUnknownId() throws BackendException {
		assertTrue(backend.getTransactionSummary(Integer.MAX_VALUE).isEmpty());
	}


	// Verifies summary lookup by reference returns the matching summary.
	@Test
	void getTransactionSummaryByReferenceReturnsMatchingSummary() throws Exception {
		Account account = createAccount(createCustomer(), 10);
		backend.deposit(account.getNumber(), 5);
		String reference = backend.getTransactionHistory(account.getNumber()).get(0).getReference();

		TransactionSummary summary = backend.getTransactionSummary(reference).orElseThrow();

		assertEquals(reference, summary.getReference());
		assertEquals(account.getNumber(), summary.getFromAccountNumber());
		assertEquals(5, summary.getAmount(), 0.001);
	}


	// Verifies a reference lookup maps both sides of a transfer summary.
	@Test
	void getTransactionSummaryByReferenceReturnsTransferSummary() throws Exception {
		Customer customer = createCustomer();
		Account from = createAccount(customer, 100);
		Account to = createAccount(customer, 25);
		backend.transfer(from.getNumber(), to.getNumber(), 30);
		Transaction debit = backend.getTransactionHistory(from.getNumber()).get(0);
		Transaction credit = backend.getTransactionHistory(to.getNumber()).get(0);

		TransactionSummary summary = backend.getTransactionSummary(debit.getReference()).orElseThrow();

		assertEquals(debit.getReference(), summary.getReference());
		assertEquals(debit.getId(), summary.getFromTransactionId());
		assertEquals(from.getNumber(), summary.getFromAccountNumber());
		assertEquals(credit.getId(), summary.getToTransactionId().orElseThrow());
		assertEquals(to.getNumber(), summary.getToAccountNumber().orElseThrow());
		assertEquals(30, summary.getAmount(), 0.001);
		assertEquals(TransactionType.TRANSFER, summary.getType());
	}


	// Checks an unknown reference has no summary.
	@Test
	void getTransactionSummaryByReferenceReturnsEmptyForUnknownReference() throws BackendException {
		assertTrue(backend.getTransactionSummary("missing-reference").isEmpty());
	}


	// Insert a customer and return it with the database-generated ID populated.
	private Customer createCustomer() throws Exception {
		Customer customer = new Customer("Test Customer", "customer@example.test", "555-0110");
		backend.createCustomer(customer);
		return new Customer(customerIdByEmail(customer.getEmail()), customer.getName(),
				customer.getEmail(), customer.getPhone());
	}


	// Insert an account for the customer and return its persisted representation.
	private Account createAccount(Customer customer, double balance) throws Exception {
		Account account = new Account(customer.getId(), AccountType.CURRENT, 0);
		long number = backend.createAccount(account);

		// New accounts must start at zero; seed fixtures directly so setup doesn't add transactions.
		if (balance != 0.0) {
			try (Connection connection = openConnection();
					PreparedStatement statement = connection.prepareStatement(
							"UPDATE accounts SET balance = ? WHERE number = ?")) {
				statement.setDouble(1, balance);
				statement.setLong(2, number);
				if (statement.executeUpdate() != 1) {
					throw new SQLException("Could not seed the account balance");
				}
			}
		}

		return new Account(number, customer.getId(), AccountType.CURRENT, balance, account.getDate());
	}


	// Retrieve the generated customer ID for assertions and account setup.
	private int customerIdByEmail(String email) throws SQLException {
		try (Connection connection = openConnection();
				PreparedStatement statement = connection.prepareStatement(
						"SELECT id FROM customers WHERE email = ?")) {
			statement.setString(1, email);
			try (ResultSet results = statement.executeQuery()) {
				if (!results.next()) {
					throw new SQLException("Customer was not inserted");
				}
				return results.getInt(1);
			}
		}
	}


	// Return whether a customer row exists for the email.
	private boolean customerExistsByEmail(String email) throws SQLException {
		try (Connection connection = openConnection();
				PreparedStatement statement = connection.prepareStatement(
						"SELECT id FROM customers WHERE email = ?")) {
			statement.setString(1, email);
			try (ResultSet results = statement.executeQuery()) {
				return results.next();
			}
		}
	}


	// Return whether the account row with the given generated number exists.
	private boolean accountExists(long accountNumber) throws SQLException {
		try (Connection connection = openConnection();
				PreparedStatement statement = connection.prepareStatement(
						"SELECT number FROM accounts WHERE number = ?")) {
			statement.setLong(1, accountNumber);
			try (ResultSet results = statement.executeQuery()) {
				return results.next();
			}
		}
	}


	// Open a direct H2 connection for test setup and database assertions.
	private Connection openConnection() throws SQLException {
		return DriverManager.getConnection(
				dbProperties.getProperty(JDBC_URL_KEY),
				dbProperties.getProperty(JDBC_USERNAME_KEY),
				dbProperties.getProperty(JDBC_PASSWORD_KEY));
	}


	// Adapt H2 connections to the JDBC behavior BankOperations expects.
	private Connection openOperationConnection() throws SQLException {
		Connection connection = openConnection();

		// H2 resolves CREATE VIEW dependencies when prepared, unlike MySQL. Delay
		// preparing the view statement until BankOperations executes the preceding DDL.
		return (Connection) Proxy.newProxyInstance(
				Connection.class.getClassLoader(),
				new Class<?>[] { Connection.class },
				(proxy, method, args) -> {
					if ("prepareStatement".equals(method.getName())
							&& args != null
							&& args[0] instanceof String
							&& ((String) args[0]).startsWith("CREATE OR REPLACE VIEW")) {
						String sql = (String) args[0];
						return Proxy.newProxyInstance(
								PreparedStatement.class.getClassLoader(),
								new Class<?>[] { PreparedStatement.class },
								(statementProxy, statementMethod, statementArgs) -> {
									if ("execute".equals(statementMethod.getName())) {
										try (PreparedStatement statement = connection.prepareStatement(sql)) {
											return statement.execute();
										}
									}
									if ("close".equals(statementMethod.getName())) {
										return null;
									}
									throw new UnsupportedOperationException(statementMethod.getName());
								});
					}
					if ("prepareStatement".equals(method.getName())
							&& args != null
							&& args[0] instanceof String
							&& ((String) args[0]).startsWith(
									"SELECT id FROM transactions WHERE reference = ?")) {
						return connection.prepareStatement((String) args[0],
								ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_READ_ONLY);
					}

					try {
						return method.invoke(connection, args);
					} catch (InvocationTargetException e) {
						throw e.getCause();
					}
				});
	}


	// Check database metadata for the expected table or view.
	private boolean hasObject(Connection connection, String name, String type) throws SQLException {
		try (ResultSet objects = connection.getMetaData().getTables(null, null, name, new String[] { type })) {
			return objects.next();
		}
	}
}

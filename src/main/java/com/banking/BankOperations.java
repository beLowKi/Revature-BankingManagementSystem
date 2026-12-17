package com.banking;

import java.io.IOException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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
import com.banking.operations.BankingOperations;
import com.banking.utility.AccountNumberGenerator;
import com.mysql.cj.jdbc.exceptions.MysqlDataTruncation;

/**
 * Base implementation of backend bank service.
 */
public final class BankOperations implements BankingOperations {

	// Dedicated logger for this class
	private static final Logger LOG = LoggerFactory.getLogger(BankingOperations.class);;
	
	// Singleton instance
	private static BankOperations instance = null;
	
	
	private BankOperations() throws BackendException {
		this.init();
	};
	

	/**
	 * @return                  BankOperations singleton
	 * @throws BackendException If any exceptions occur
	 */
	public static BankOperations getInstance() throws BackendException {
		if ( instance == null ) {
			instance = new BankOperations();
		}

		return instance;
	}


	// Initializes model tables in database
	// @formatter:off
	private void init() throws BackendException {

		// Executing statements
		// @formatter:off
		try (
			Connection conn = DbConnection.get();
			
			// Creates 'customers' table
			PreparedStatement createCustomers = conn.prepareStatement(
				"CREATE TABLE IF NOT EXISTS " + Customer.TABLE + " (\n" +
					"\tid 		INTEGER PRIMARY KEY AUTO_INCREMENT, \n" +
					"\tname 	VARCHAR(100) NOT NULL, \n" +
					"\temail 	VARCHAR(100) UNIQUE NOT NULL, \n" +
					"\tphone 	VARCHAR(15) NOT NULL \n" +
				");"
			);

			// Creates 'accounts' table
			PreparedStatement createAccounts = conn.prepareStatement( 
				"CREATE TABLE IF NOT EXISTS " + Account.TABLE + " (\n" +
					"\tnumber 			BIGINT PRIMARY KEY AUTO_INCREMENT, \n" +
					"\tcustomer_id 		INTEGER, \n" +
					"\taccount_type 	VARCHAR(20) NOT NULL, \n" +
					"\tbalance 			DECIMAL(12, 2) NOT NULL, \n" +
					"\tdate 			DATE NOT NULL, \n" +			
					"\tFOREIGN KEY (customer_id) REFERENCES customers (id) \n" +
					"\tON DELETE CASCADE \n" +
					"\tON UPDATE CASCADE \n" +
				");"
			);	

			// Creates index for 'accounts' (customer_id) since Accounts are
			// frequently searched by their respective customer
			PreparedStatement createAccountsCustomerIdIndex = conn.prepareStatement(
				"CREATE INDEX idx_customer_id " +
				"ON " + Account.TABLE + " (customer_id);"
			);
			
			// Creates 'transactions' table
			PreparedStatement createTransactions = conn.prepareStatement( 
				"CREATE TABLE IF NOT EXISTS " + Transaction.TABLE + " (\n" +
					"\tid				INTEGER PRIMARY KEY AUTO_INCREMENT, \n" +
					"\taccount_number	BIGINT, \n" +
					"\ttype				VARCHAR(20), \n" +
					"\tamount			DECIMAL(12,2) NOT NULL, \n" +
					"\treference		VARCHAR(50) NOT NULL, \n" +
					"\tdate				TIMESTAMP NOT NULL, \n" +
					"\tFOREIGN KEY (account_number) REFERENCES accounts (number) \n" +
					"\tON DELETE CASCADE \n" +
					"\tON UPDATE CASCADE \n" +
				");"
			);

			// Creates a view of transaction summaries where each row describes a transaction
			PreparedStatement createTransSummaries = conn.prepareStatement(
				"CREATE OR REPLACE VIEW " + TransactionSummary.VIEW + " AS " +
				"SELECT " +
				"    t1.id AS from_transaction_id, " +
				"    t1.account_number AS from_account_number, " +
				"    t2.id AS to_transaction_id, " +
				"    t2.account_number AS to_account_number, " +
				"    ABS(t1.amount) AS amount, " +
				"    t1.type AS type, " +
				"    t1.reference AS reference, " +
				"    t1.date AS date " +
				"FROM " + Transaction.TABLE + " t1 " +
				"JOIN " + Transaction.TABLE + " t2 " +
				"    ON t1.reference = t2.reference " +
				"   AND t1.id < t2.id " +
				"WHERE t1.type = 'TRANSFER' " +
				"  AND t2.type = 'TRANSFER' " +
				"UNION ALL " +
				"SELECT " +
				"    t.id AS from_transaction_id, " +
				"    t.account_number AS from_account_number, " +
				"    NULL AS to_transaction_id, " +
				"    NULL AS to_account_number, " +
				"    ABS(t.amount) AS amount, " +
				"    t.type AS type, " +
				"    t.reference AS reference, " +
				"    t.date AS date " +
				"FROM " + Transaction.TABLE + " t " +
				"WHERE t.type <> 'TRANSFER'"
			);

			// Creates index for 'transactions' (account_number) to
			// optimize transaction history queries
			PreparedStatement createTransactionAccountNumIndex = conn.prepareStatement(
				"CREATE INDEX idx_account_number " +
				"ON " + Transaction.TABLE + " (account_number);"
			);

		// @formatter:on
		) {
			
			conn.setAutoCommit(false);
			
			createCustomers.execute();
			createAccounts.execute();
			createTransactions.execute();
			createTransSummaries.execute();
			
			// MySQL doesn't have an equivalent to CREATE INDEX/VIEW IF NOT EXISTS,
			// so this will throw an Exception if the index already exists.
			// NOTE you could query INFORMATION_SCHEMA.STATISTICS to know 
			// for sure according to https://dba.stackexchange.com/a/24541,
			// but I've chosen not to for simplicity.
			try {
				createAccountsCustomerIdIndex.execute();
				createTransactionAccountNumIndex.execute();
				
			} catch (SQLException e) {

				// MySQL Error code 1061 will be returned on clashing with pre-existing index
				// Anything else is rethrown as unexpected error.
				// https://dev.mysql.com/doc/mysql-errors/8.0/en/server-error-reference.html
				if ( e.getErrorCode() != 1061 ) {
					LOG.error(
						"Unexpected error prevented creation of DB indexes: ERR_CODE-" + 
						e.getErrorCode() + " " + e.getMessage()
					);
					throw e;
				}
			
			}

			conn.commit();
		
		// SQLExceptions log their error code instead of the full message
		} catch ( SQLException e ) {
			LOG.error("Initialization Error: ERR_CODE " + e.getErrorCode());
			
			// 2 codes worth giving unique messages for because they're "server" errors not user errors:
			// ERR_CODE 0 means failed to connect to server;
			// ERR_CODE 1045 means invalid username, password, or both
			// https://dev.mysql.com/doc/connector-net/en/connector-net-connections-errors.html
			String errMessage = "Initialization Error: ";
			
			if ( e.getErrorCode() == 0 ) {
				errMessage += "Failed to connect to database server";
			} else if ( e.getErrorCode() == 1045 ) {
				errMessage += "Fatal backend error; contact support";
			} 
			
			BackendException be = new BackendException( errMessage );
			be.addSuppressed( e );
			throw be;
			
		} catch ( ClassNotFoundException | IOException e ) {
			final String msg = "Initialization Error: " + e.getMessage();
			LOG.error(msg);
			
			BackendException be = new BackendException( msg );
			be.addSuppressed( e );
			throw be;
		}

	}


	@Override
	public int createCustomer( Customer c ) throws NullPointerException, BackendException {

		// Checking if Customer is null
		if ( c == null ) {
			throw new NullPointerException( "Customer must not be null" );
		}

		// Executing query
		try ( 
			Connection conn = DbConnection.get(); 
			PreparedStatement stmt = conn.prepareStatement( 
				"INSERT INTO " + Customer.TABLE + " (name, email, phone) VALUES (?, ?, ?)",
				PreparedStatement.RETURN_GENERATED_KEYS
			);
		) {

			conn.setAutoCommit(false);
			
			stmt.setString(1, c.getName());
			stmt.setString(2, c.getEmail());
			stmt.setString(3, c.getPhone());

			// 'false' is returned because query was successfully
			// sent to the database but, for some reason, failed to
			// add a row to the customers table
			if ( stmt.executeUpdate() != 1 ) {
				conn.rollback();
				final String msg = "Failed to add Customer; no database error received";
				throw new BackendException( msg );
			}

			// Getting generated Customer ID for log
			ResultSet keys = stmt.getGeneratedKeys();
			if (!keys.next()) {
				conn.rollback();
				final String msg = "Failed to add Customer; could not retrieve generated ID";
				throw new BackendException(msg);
			}
			
			conn.commit();

			final int id = keys.getInt(1);
			LOG.info("Created Customer#" + id);
			return id;

		} catch ( BackendException e ) {
			LOG.error("Error creating Customer: " + e.getMessage(), e);
			throw e;

		// This exception is thrown when VARCHARs, like all of Customer's String
		// fields, exceed their character limit.
		} catch ( MysqlDataTruncation e ) {
			BackendException be = new BackendException( "Invalid string input; " + e.getMessage() );
			LOG.error("Error creating Customer: " + be.getMessage(), e);
			be.addSuppressed( e );
			throw be;

		} catch ( Exception e ) {
			final String msg = "Error creating Customer: " + e.getMessage();
			LOG.error(msg);
			
			BackendException be = new BackendException( msg );
			be.addSuppressed( e );
			throw be;
		}

	}


	@Override
	public Optional<Customer> getCustomer( int customerId ) throws BackendException {

		// Catching negative IDs before touching database
		if ( customerId < 0 ) {
			return Optional.empty();
		}

		// Executing query
		try ( 
			Connection conn = DbConnection.get(); 
			PreparedStatement stmt = conn.prepareStatement( 
				"SELECT * FROM " + Customer.TABLE + " WHERE id = ? LIMIT 1;"
			);
		) {

			stmt.setInt(1, customerId);
			
			ResultSet result = stmt.executeQuery();
			if ( !result.next() ) {
				return Optional.empty();
			}

			// Converting returned row into a Customer object
			return Optional.of(mapCustomerRow(result));

		} catch ( Exception e ) {
			final String msg = "Error getting Customer#" + customerId + ": " + e.getMessage();
			LOG.error(msg, e);
			BackendException be = new BackendException(msg);
			be.addSuppressed( e );
			throw be;
		}

	}


	@Override
	public long createAccount( Account a ) throws InvalidAccountException, BackendException {

		// Checking for null input
		if ( a == null ) {
			throw new NullPointerException( "Account cannot be null" );
		}

		// Catches negative balance; Account's must init with a balance of 0
		if ( Math.abs(a.getBalance()) > 0.0  ) {
			throw new InvalidAccountException("New accounts must have a balance of 0.");
		}

		// Executing query
		try ( 
			Connection conn = DbConnection.get(); 
			PreparedStatement stmt = conn.prepareStatement( 
				"INSERT INTO " + Account.TABLE + " VALUES (?, ?, ?, ?, ?)"

				// This option allows the returning of the DB-generated Account.id
				// PreparedStatement.RETURN_GENERATED_KEYS 
			); 
		) {

			// Generating account number
			final long accNumber = genAccountNumber(conn);
			
			stmt.setLong(1, accNumber);
			stmt.setInt(2, a.getCustomerId());
			stmt.setString(3, a.getAccountType().getValue());
			stmt.setDouble(4, a.getBalance());
			stmt.setDate(5, a.getDate());
			
			// Return should be 1 for the number of rows inserted
			if ( stmt.executeUpdate() != 1 ) {
				final String msg = "Failed to create Account; no database error";
				throw new BackendException(msg);
			}
			
			// Logging new row
			LOG.info("Created new Account#" + accNumber);
			
			// Returns generated account number
			return accNumber;

		} catch ( BackendException e ) {
			LOG.error("Error creating Account: " + e.getMessage(), e);
			throw e;

		} catch ( Exception e ) {
			final String msg = "Error creating Account: " + e.getMessage();
			LOG.error(msg);
			
			BackendException be = new BackendException( msg );
			be.addSuppressed( e );
			throw be;
		}

	}


	@Override
	public Optional<Account> getAccount( long accountNumber ) throws BackendException {

		// Catching negative ID before touching database
		if ( accountNumber < 0 ) {
			return Optional.empty();
		}

		// Executing query
		try (
			Connection conn = DbConnection.get();
			PreparedStatement stmt = conn.prepareStatement(
				"SELECT * FROM " + Account.TABLE + " WHERE number = ? LIMIT 1;" 
			)
		) {

			stmt.setLong(1, accountNumber);

			ResultSet result = stmt.executeQuery();
			if ( !result.next() ) {
				return Optional.empty();
			}

			// Loading Account 
			return Optional.of(mapAccountRow(result));

		} catch ( Exception e ) {
			final String msg = "Error getting Account#" + accountNumber + ": " + e.getMessage();
			LOG.error(msg, e);
			BackendException be = new BackendException(msg);
			be.addSuppressed( e );
			throw be;
		}

	}


	@Override
	public List<Account> getAccountsOf( int customerId ) throws IllegalArgumentException, BackendException {

		// Catching invalid arguments before touching the database
		if ( customerId <= 0 ) {
			throw new IllegalArgumentException( "Customer ID must be greater than 0" );
		}

		// Executing statement
		try (
			Connection conn = DbConnection.get();
			PreparedStatement stmt = conn.prepareStatement(
				"SELECT * FROM " + Account.TABLE + " WHERE customer_id = ?;"
			)
		) {

			stmt.setInt(1, customerId);
			
			ResultSet results = stmt.executeQuery();
			List<Account> accounts = new ArrayList<>();

			// Extracting Accounts
			while ( results.next() ) {
				accounts.add( mapAccountRow(results) );
			}

			return accounts;

		} catch ( Exception e ) {
			final String msg = "Error getting Accounts for Customer#" + customerId + ": " + e.getMessage();
			LOG.error(msg, e);
			BackendException be = new BackendException( msg );
			be.addSuppressed( e );
			throw be;
		}

	}


	@Override
	public List<Account> getAccountsOf( Customer c ) throws NullPointerException, BackendException {
		return getAccountsOf( c.getId() );
	}

	
	@Override
	public void deposit(
		long accountNumber,
		double amount
	) throws IllegalArgumentException, InvalidAccountException, BackendException {

		// Catching illegal arguments before touching database
		if ( accountNumber <= 0 ) {
			throw new IllegalArgumentException( "Account number must be greater than 0" );
		}
		if ( amount <= 0.0 ) {
			throw new IllegalArgumentException( "Deposit amount must be greater than 0" );
		}

		// NOTE this results in 2 database calls, but 
		// produces a more informative Exception than if the later query fails 
		if ( getAccount(accountNumber).isEmpty() ) {
			throw new InvalidAccountException("Account#" + accountNumber + " does not exist");
		}

		// Executing statement
		try (
			Connection conn = DbConnection.get();
			PreparedStatement stmt = conn.prepareStatement(
				"UPDATE " + Account.TABLE + " SET balance = balance + ? WHERE number = ?;"
			);
			PreparedStatement recordTransaction = prepTransactionStmt( conn );
		) {

			conn.setAutoCommit( false );

			stmt.setDouble(1, amount);
			stmt.setLong(2, accountNumber);

			if ( stmt.executeUpdate() != 1 ) {
				conn.rollback();
				throw new BackendException( "Failed to update Account balance" );
			}

			// Adding transaction record
			recordTransaction.setLong( 1, accountNumber );
			recordTransaction.setString( 2, TransactionType.DEPOSIT.getValue() );
			recordTransaction.setDouble( 3, amount );
			recordTransaction.setString( 4, genTransactionRef().toString() );
			recordTransaction.setTimestamp( 5, Timestamp.from( Instant.now() ) );
			if ( recordTransaction.executeUpdate() != 1 ) {
				conn.rollback();
				throw new BackendException( "Failed to update transaction history" );
			}
			
			conn.commit();
			LOG.info("Deposit recorded for Account#" + accountNumber + ": amount=" + amount);

		} catch ( BackendException e ) {
			LOG.error("Error making deposit for Account#" + accountNumber + ": " + e.getMessage(), e);
			throw e;

		} catch ( Exception e ) {
			final String msg = "Error making deposit for Account#" + accountNumber + ": " + e.getMessage();
			LOG.error(msg, e);
			BackendException be = new BackendException( msg );
			be.addSuppressed( e );
			throw be;
		}

	}


	@Override
	public void deposit(
		Account a,
		double amount
	) throws NullPointerException, IllegalArgumentException, InvalidAccountException, BackendException {
		deposit( a.getNumber(), amount );
	}


	@Override
	public void withdraw(
		long accountNumber,
		double amount
	) throws InsufficientBalanceException, InvalidAccountException, BackendException {

		// Catching illegal arguments before touching database
		if ( accountNumber <= 0 ) {
			throw new IllegalArgumentException( "Account number must be greater than 0" );
		}
		if ( amount <= 0.0 ) {
			throw new IllegalArgumentException( "Withdrawal amount must be greater than 0" );
		}

		// Checking Account balance to ensure it
		// has enough funds to withdraw
		Account acc = getAccount( accountNumber ).orElse(null);
		if ( acc == null ) {
			throw new InvalidAccountException("Account#" + accountNumber + " does not exist");
		}
		if ( acc.getBalance() < amount ) {
			throw new InsufficientBalanceException( "Withdrawal denied; insufficient funds" );
		}

		// Executing statement
		try (
			Connection conn = DbConnection.get();
			PreparedStatement stmt = conn.prepareStatement(
				"UPDATE " + Account.TABLE + " SET balance = balance - ? WHERE number = ?;"
			);
			PreparedStatement recordTransaction = prepTransactionStmt( conn );
		) {
			
			conn.setAutoCommit( false );
			
			stmt.setDouble(1, amount);
			stmt.setLong(2, accountNumber);
			
			if ( stmt.executeUpdate() != 1 ) {
				throw new BackendException( "Failed to update Account balance" );
			}

			// Adding transaction record
			recordTransaction.setLong( 1, accountNumber );
			recordTransaction.setString( 2, TransactionType.WITHDRAWAL.getValue() );
			recordTransaction.setDouble( 3, -amount );
			recordTransaction.setString( 4, genTransactionRef().toString() );
			recordTransaction.setTimestamp( 5, Timestamp.from( Instant.now() ) );
			if ( recordTransaction.executeUpdate() != 1 ) {
				conn.rollback();
				throw new BackendException( "Failed to update transaction history" );
			}
			
			conn.commit();
			LOG.info("Withdrawal recorded for Account#" + accountNumber + ": amount=" + amount);

		} catch ( BackendException e ) {
			LOG.error("Error making withdrawal for Account#" + accountNumber + ": " + e.getMessage(), e);
			throw e;

		} catch ( Exception e ) {
			final String msg = "Error making withdrawal for Account#" + accountNumber + ": " + e.getMessage();
			LOG.error(msg, e);
			BackendException be = new BackendException( msg );
			be.addSuppressed( e );
			throw be;
		}

	}


	@Override
	public void withdraw(
		Account a,
		double amount
	) throws NullPointerException, InsufficientBalanceException, InvalidAccountException, BackendException {
		withdraw( a.getNumber(), amount );
	}


	@Override
	public void transfer(
		long fromAccountNumber,
		long toAccountNumber,
		double amount
	) throws InsufficientBalanceException, SelfTransferException, InvalidAccountException, IllegalArgumentException, BackendException {

		// Catching illegal arguments
		if ( fromAccountNumber <= 0 ) {
			throw new IllegalArgumentException( "Sender Account number must be greater than 0" );
		}
		if ( toAccountNumber <= 0 ) {
			throw new IllegalArgumentException( "Receiver Account number must be greater than 0" );
		}
		if ( amount <= 0.00 ) {
			throw new IllegalArgumentException( "Transfer amount must be greater than 0" );
		}

		// Prevents an account from transferring to itself
		if ( fromAccountNumber == toAccountNumber ) {
			throw new SelfTransferException( "An account cannot make a transfer to itself" );
		}

		// TODO merge both account verifications into one call?
		// current method touches database twice
		
		// Ensuring sender has enough funds
		final Account sender = getAccount(fromAccountNumber).orElse(null);
		if (sender == null) {
			throw new InvalidAccountException("Account#" + fromAccountNumber + " does not exist");
		}
		if ( sender.getBalance() < amount ) {
			throw new InsufficientBalanceException( "Sending account has insufficient balance for transfer" );
		}

		// Ensuring the receiver exists
		final Account receiver = getAccount(toAccountNumber).orElse(null);
		if (receiver == null) {
			throw new InvalidAccountException("Account#" + toAccountNumber +" does not exist");
		}
		
		// Creating reference and date for transaction records
		final Timestamp date = Timestamp.from( Instant.now() );
		final UUID ref = genTransactionRef();

		// Executing queries
		try (
			Connection conn = DbConnection.get();
			PreparedStatement deduct = conn.prepareStatement(
				"UPDATE " + Account.TABLE + " SET balance = balance - ? WHERE number = ?"
			);
			PreparedStatement addTo = conn.prepareStatement(
				"UPDATE " + Account.TABLE + " SET balance = balance + ? WHERE number = ?"
			);
			PreparedStatement record = conn.prepareStatement(
				"INSERT INTO " + Transaction.TABLE + " (account_number, type, amount, reference, date) VALUES " +
				"(?, ?, ?, ?, ?), (?, ?, ?, ?, ?);"
			);
		) {

			conn.setAutoCommit( false );

			// A nested try-catch is used to explicitly rollback
			// the transaction on any Exception since, according to the docs,
			// whether this happens on "close" is implementation-defined.
			// src: https://docs.oracle.com/javase/8/docs/api/java/sql/Connection.html#close
			try {
				
				// Deducting balance from sender
				deduct.setDouble(1, amount);
				deduct.setLong(2, fromAccountNumber);
				
				if ( deduct.executeUpdate() != 1 ) {
					conn.rollback();
					throw new BackendException( 
						"Failed to deduct balance from sender account" 
					);
				}

				// Adding to receiver balance
				addTo.setDouble(1, amount);
				addTo.setLong(2, toAccountNumber);
				
				if ( addTo.executeUpdate() != 1 ) {
					conn.rollback();
					throw new BackendException( 
						"Failed to increase balance of receiver account" 
					);
				}

				// Recording transaction
				record.setLong(1, fromAccountNumber);
				record.setString(2, TransactionType.TRANSFER.getValue());
				record.setDouble(3, -amount);
				record.setString(4, ref.toString());
				record.setTimestamp(5, date);

				record.setLong(6, toAccountNumber);
				record.setString(7, TransactionType.TRANSFER.getValue());
				record.setDouble(8, amount);
				record.setString(9, ref.toString());
				record.setTimestamp(10, date);
				
				if ( record.executeUpdate() != 2 ) {
					conn.rollback();
					throw new BackendException( 
						"Failed to update transaction history" 
					);
				}
				
			} catch (BackendException e) {
				conn.rollback();
				throw e;

			} catch(Exception e) {
				conn.rollback();
				
				BackendException be = new BackendException( e.getMessage() );
				be.addSuppressed( e );
				throw be;
			}

			conn.commit();
			LOG.info("Transfer recorded from Account#" + fromAccountNumber + " to Account#" + toAccountNumber
				+ ": amount=" + amount);

		} catch ( BackendException e ) {
			LOG.error("Error transferring from Account#" + fromAccountNumber + " to Account#" + toAccountNumber
				+ ": " + e.getMessage(), e);
			throw e;

		} catch ( Exception e ) {
			final String msg = "Error transferring from Account#" + fromAccountNumber + " to Account#"
				+ toAccountNumber + ": " + e.getMessage();
			LOG.error(msg, e);
			BackendException be = new BackendException( msg );
			be.addSuppressed( e );
			throw be;
		}

	}


	@Override
	public void transfer(
		Account from,
		Account to,
		double amount
	) throws InsufficientBalanceException, NullPointerException, IllegalArgumentException, InvalidAccountException, BackendException, SelfTransferException {
		transfer( from.getNumber(), to.getNumber(), amount );
	}


	@Override
	public List<Transaction> getTransactionHistory( long accNumber ) throws IllegalArgumentException, BackendException {
		
		// Catching illegal argument
		if (accNumber <= 0) {
			throw new IllegalArgumentException("Invalid Account number; must be greater than 0");
		}		

		// Executing query
		try (
			Connection conn = DbConnection.get();
			PreparedStatement stmt = conn.prepareStatement(
				"SELECT * FROM " + Transaction.TABLE + 
				" WHERE account_number = ?" +
				" ORDER BY date ASC;"
			);
		) {
			
			stmt.setLong(1, accNumber);
			final ResultSet rs = stmt.executeQuery();

			// Extracting results
			List<Transaction> history = new ArrayList<>();

			while (rs.next()) {
				history.add(mapTransactionRow(rs));
			}

			return history;
			
		} catch (Exception e) {
			final String msg = "Error getting transaction history for Account#" + accNumber + ": " + e.getMessage();
			LOG.error(msg, e);
			BackendException be = new BackendException( msg );
			be.addSuppressed( e );
			throw be;
		}
		
	}


	@Override
	public List<Transaction> getTransactionHistory( final Account acc ) throws NullPointerException, BackendException {
		return getTransactionHistory(acc.getNumber());
	}


	@Override
	public Optional<Transaction> getTransaction( 
		final int transId 
	) throws IllegalArgumentException, BackendException {

		// Catching illegal argument
		if (transId <= 0) {
			throw new IllegalArgumentException("Invalid Transaction ID; must be greater than 0");
		}

		// Executing query
		try (
			Connection conn = DbConnection.get();
			PreparedStatement stmt = conn.prepareStatement(
				"SELECT * FROM " + Transaction.TABLE + " WHERE id = ?"
			);
		) {

			stmt.setInt(1, transId);

			ResultSet rs = stmt.executeQuery();
			if (!rs.next()) {
				return Optional.empty();
			}

			return Optional.of(mapTransactionRow(rs));

			
		} catch (Exception e) {
			final String msg = "Error getting Transaction#" + transId + ": " + e.getMessage();
			LOG.error(msg, e);
			BackendException be = new BackendException(msg);
			be.addSuppressed(e);
			throw be;
		}

	}
	

	@Override
	public List<Transaction> getTransactions( 
		final String ref 
	) throws NullPointerException, BackendException {

		// Catching illegal argument
		if (ref == null) {
			throw new NullPointerException("Invalid reference; cannot be null");
		}

		List<Transaction> transactions = new ArrayList<>();
		
		// Executing query
		try (
			Connection conn = DbConnection.get();
			PreparedStatement stmt = conn.prepareStatement(
				"SELECT * FROM " + Transaction.TABLE + " WHERE reference = ?"
			);
		) {
			
			stmt.setString(1, ref);
			ResultSet rs = stmt.executeQuery();
			
			// Mapping results to Transaction(s)
			while (rs.next()) {
				transactions.add(mapTransactionRow(rs));
			}
			
		} catch (Exception e) {
			final String msg = "Error getting Transactions for reference " + ref + ": " + e.getMessage();
			LOG.error(msg, e);
			BackendException be = new BackendException(msg);
			be.addSuppressed(e);
			throw be;
		}

		return transactions;
		
	}


    @Override
    public Optional<TransactionSummary> getTransactionSummary(
		int transId
	) throws IllegalArgumentException, BackendException {

		// Catching illegal arguments
		if (transId <= 0) {
			throw new IllegalArgumentException("Invalid Transaction ID; must be greater than 0");
		}

		// Executing query
		try (
			Connection conn = DbConnection.get();
			PreparedStatement stmt = conn.prepareStatement(
				"SELECT * FROM " + TransactionSummary.VIEW + 
				" WHERE from_transaction_id = ? OR to_transaction_id = ?"
			);
		) {

			stmt.setInt(1, transId);
			stmt.setInt(2, transId);
			ResultSet rs = stmt.executeQuery();

			// Mapping to TransactionSummary
			if (!rs.next()) {
				return Optional.empty();
			}

			return Optional.of(mapTransactionSummaryRow(rs));
			
		} catch (Exception e) {
			final String msg = "Error getting TransactionSummary for Transaction#" + transId + ": " + e.getMessage();
			LOG.error(msg, e);
			BackendException be = new BackendException(msg);
			be.addSuppressed(e);
			throw be;
		}
		
    }


    @Override
    public Optional<TransactionSummary> getTransactionSummary(
		String ref
	) throws NullPointerException, BackendException {
        
		// Catching illegal argument
		if (ref == null) {
			throw new NullPointerException("Invalid reference; cannot be null");
		}

		// Executing query
		try (
			Connection conn = DbConnection.get();
			PreparedStatement stmt = conn.prepareStatement(
				"SELECT * FROM " + TransactionSummary.VIEW + " WHERE reference = ?"
			);
		) {

			stmt.setString(1, ref);
			ResultSet rs = stmt.executeQuery();

			// Catching when 0 summaries are returned
			if (!rs.next()) {
				return Optional.empty();
			}

			// Mapping to TransactionSummary
			return Optional.of(mapTransactionSummaryRow(rs));

		} catch (Exception e) {
			final String msg = "Error getting TransactionSummary for reference " + ref + ": " + e.getMessage();
			LOG.error(msg, e);
			BackendException be = new BackendException(msg);
			be.addSuppressed(e);
			throw be;
		} 
		
    }


	/**
	 * Generates and returns a unique {@link Transaction} reference UUID.
	 * 
	 * @throws BackendException for all exceptions.
	 */
	private UUID genTransactionRef() throws BackendException {

		ResultSet rs;
		UUID ref;
		boolean collision;

		try (
			Connection conn = DbConnection.get();
			PreparedStatement stmt = conn.prepareStatement(
				"SELECT id FROM " + Transaction.TABLE + " WHERE reference = ?",
				ResultSet.TYPE_SCROLL_INSENSITIVE,
				ResultSet.CONCUR_READ_ONLY
			)
		) {

			do {

				ref = UUID.randomUUID();
				stmt.setString( 1, ref.toString() );
				rs = stmt.executeQuery();
				rs.next();

				collision = rs.last();
				if ( collision ) {
					LOG.debug("Generated transaction reference already exists; retrying");
				}
			} while ( collision );

		} catch ( Exception e ) {
			BackendException be = new BackendException( 
				"Transaction Ref Generation failed: " + 
				e.getMessage() 
			);
			be.addSuppressed( e );
			throw be;
		}

		return ref;

	}


	/**
	 * Generates and returns an Account number not found in the database.
	 */
	private long genAccountNumber( final Connection conn ) throws BackendException {
		Long num = null;

		do { 
			
			num = AccountNumberGenerator.next();
			try (PreparedStatement stmt = conn.prepareStatement(
				"SELECT number FROM " + Account.TABLE + " WHERE number = ? LIMIT 1;"
			)) {

				stmt.setLong(1, num);
				ResultSet rs = stmt.executeQuery();

				// Collision; account number already exists
				if (rs.next()) {
					LOG.debug("Generated Account#{} already exists; retrying", num);
					num = null;
				}
				
			} catch (SQLException e) {
				BackendException be = new BackendException("Error generating Account number: " + e.getMessage());
				be.addSuppressed(e);
				throw be;
			}
			
		} while (num == null);
		
		return num;
	}
	

	// Returns a prepared statement that updates transaction history.
	// Parameters are account_number, type, amount, reference, and date in that order.
	private PreparedStatement prepTransactionStmt( final Connection conn ) throws SQLException {
		final String recordTransactionStr =
			"INSERT INTO " + Transaction.TABLE + " (account_number, type, amount, reference, date) "
				+ "VALUES (?, ?, ?, ?, ?)";

		return conn.prepareStatement( recordTransactionStr );
	}


	// Maps the current row of a ResultSet to a Customer.
	private Customer mapCustomerRow(ResultSet rs) throws SQLException {
		final int id = rs.getInt( "id" );
		final String name = rs.getString( "name" );
		final String email = rs.getString( "email" );
		final String phone = rs.getString( "phone" );
		return new Customer( id, name, email, phone );
	}


	// Maps the current row of a ResultSet to an Account.
	private Account mapAccountRow(
		ResultSet rs
	) throws SQLException, IllegalArgumentException {
		
		final long number = rs.getLong( "number" );
		final int actualCustomerId = rs.getInt( "customer_id" );
		final AccountType type = AccountType.valueOf( rs.getString( "account_type" ) );
		final double balance = rs.getDouble( "balance" );
		final Date date = rs.getDate( "date" );
		return new Account( number, actualCustomerId, type, balance, date );

	}


	// Maps the current row of a ResultSet to a Transaction.
	private Transaction mapTransactionRow(
		ResultSet rs
	) throws SQLException, IllegalArgumentException {
		
		final int id = rs.getInt("id");
		final long accountNumber = rs.getLong("account_number");
		final TransactionType type = TransactionType.valueOf(rs.getString("type"));
		final double amount = rs.getDouble("amount");
		final String ref = rs.getString("reference");
		final Timestamp ts = rs.getTimestamp("date");
		return new Transaction(id, accountNumber, type, amount, ref, ts);

	}


	// Maps the current row of a ResultSet to a TransactionSummary
	private TransactionSummary mapTransactionSummaryRow(
		ResultSet rs
	) throws SQLException, IllegalArgumentException {
		
		final int fromTransactionId = rs.getInt("from_transaction_id");
		final long fromAccountNumber = rs.getLong("from_account_number");
		final Integer toTransactionId = (Integer)rs.getObject("to_transaction_id");
		final Long toAccountNumber = (Long)rs.getObject("to_account_number");
		final double amount = rs.getDouble("amount");
		final TransactionType type = TransactionType.valueOf(rs.getString("type"));
		final String reference = rs.getString("reference");
		final Timestamp date = rs.getTimestamp("date");

		return new TransactionSummary(
			fromTransactionId, 
			fromAccountNumber, 
			toTransactionId, 
			toAccountNumber, 
			amount, 
			type, 
			reference, 
			date
		);

	}
	
}

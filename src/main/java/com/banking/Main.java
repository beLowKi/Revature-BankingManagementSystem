package com.banking;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

import com.banking.enums.AccountSelectMethod;
import com.banking.enums.AccountType;
import com.banking.exception.BackendException;
import com.banking.exception.CustomerNotFoundException;
import com.banking.model.Account;
import com.banking.model.Customer;
import com.banking.model.Transaction;
import com.banking.model.TransactionSummary;
import com.banking.operations.BankingOperations;
import com.banking.utility.InputUtility;


public class Main {

	// Initiates "Create Customer" dialogue 
	private static void createCustomer( final Scanner sc ) throws BackendException {

		// Connecting to backend service
		final BankingOperations backend = BankOperations.getInstance();

		// Collecting properties
		System.out.println( "Creating customer:" );

		System.out.print( "\tEnter name: " );
		final String name = InputUtility.getNonEmptyString( sc, false );

		System.out.print( "\tEnter email address: " );
		final String email = InputUtility.getNonEmptyString( sc, false );

		System.out.print( "\tEnter phone number: " );
		final String phone = InputUtility.getNonEmptyString( sc, false );

		// Building object
		final Customer c = new Customer( name, email, phone );

		// Adding to database
		try {
			final int id = backend.createCustomer( c );
			System.out.println( InputUtility.ANSI_GREEN + "\nSuccessfully created new Customer#" + id );

		} catch ( BackendException e ) {
			System.out.println( InputUtility.ANSI_RED + "\n" + e.getMessage() );

			// DEBUG
			//			e.printStackTrace();

		}

		// Reset console text color
		System.out.print( InputUtility.ANSI_RESET );

	}


	// Initiates "View Customer Details" dialogue
	private static void viewCustomerDetails( final Scanner sc ) throws BackendException {

		// Connecting to backend service
		final BankingOperations backend = BankOperations.getInstance();

		// Prompting user for Customer ID
		System.out.print( "\tEnter Customer ID: " );
		Integer customerId;

		try {
			customerId = InputUtility.getConditionalInput(
				sc,
				x -> ( x != null && x > 0 ),
				Integer.class,
				false,
				"\nInvalid ID; must be greater than 0"
			);
		} catch ( IllegalArgumentException e ) {
			System.out.println( InputUtility.ANSI_RED + "\n\n" + e.getMessage() + InputUtility.ANSI_RESET );

			// DEBUG
			// e.printStackTrace();
			return;
		}

		System.out.println();

		// Finding matching Customer in backend
		Customer c;

		try {
			c = backend.getCustomer( customerId ).orElse(null);
		} catch ( BackendException e ) {
			System.out.println( InputUtility.ANSI_RED + "\n" + e.getMessage() + InputUtility.ANSI_RESET );
			return;
		}

		// No Customer matching the given ID was found
		if ( c == null ) {
			System.out.println(
				InputUtility.ANSI_YELLOW + "No Customer with ID " + customerId + " found" + InputUtility.ANSI_RESET
			);
			return;
		}

		// Displaying details
		final List<String> headers = Arrays.asList( "ID", "NAME", "EMAIL", "PHONE" );
		final List<Object> row = Arrays.asList( 
			c.getId(), 
			c.getName(), 
			c.getEmail(), 
			c.getPhone() 
		);

		InputUtility.printTable( headers, Arrays.asList(row), 20 );
	}


	// Initiates "Create Account" dialogue
	private static void createAccount( final Scanner sc ) throws BackendException {

		// Connecting to backend service
		final BankingOperations backend = BankOperations.getInstance();

		// Collecting data
		System.out.println( "Creating Account:" );

		final Integer customerId;
		final AccountType type;

		// Getting valid Customer ID
		System.out.print( "\tEnter Customer ID: " );

		try {
			customerId = InputUtility.getConditionalInput(
				sc,
				x -> ( x != null && x > 0 ),
				Integer.class,
				false,
				"\nInvalid ID; must be greater than 0"
			);
		} catch ( IllegalArgumentException e ) {
			System.out.println( InputUtility.ANSI_RED + "\n\n" + e.getMessage() + InputUtility.ANSI_RESET );

			// DEBUG
			// e.printStackTrace();
			return;
		}

		// Making sure this Customer exists
		try {
			if ( backend.getCustomer( customerId ).isEmpty() ) {
				System.out.println(
					InputUtility.ANSI_RED + "\nCustomer with ID " + customerId + " not found" + InputUtility.ANSI_RESET
				);
				return;
			}
		} catch ( BackendException e ) {
			System.out.println( InputUtility.ANSI_RED + "\n" + e.getMessage() + InputUtility.ANSI_RESET );

			// DEBUG
			//			e.printStackTrace();

			return;
		}

		// Getting valid AccountType
		System.out.print( "\tEnter account type " + "(" + AccountType.SAVINGS + ", " + AccountType.CURRENT + "): " );
		type = AccountType.valueOf(
			InputUtility.getConditionalInput(
				sc,
				( s ) -> {
					try {
						AccountType.valueOf( s.toUpperCase() );
					} catch (Exception e) {
						return false;
					}

					return true;
				},
				String.class,
				false,
				"\nInvalid Account type\n"
			).toUpperCase()
		);

		// Building Account object
		// TODO generate accountNumber manually so it can be displayed
		final Account acc = new Account( customerId, type, 0.0 );
		System.out.println();

		// Saving to backend
		try {
			long number = backend.createAccount( acc );
			System.out.println( InputUtility.ANSI_GREEN + "Successfully created new " + type.getValue() + " Account#" + number );

		} catch ( Exception e ) {
			System.out.println( InputUtility.ANSI_RED + "\n" + e.getMessage() );
		}

		// Reset console text color
		System.out.print( InputUtility.ANSI_RESET );

	}

	
	// Asks the user how they'd like to select an Account
	private static Optional<AccountSelectMethod> getAccountSelectMethod( final Scanner sc ) {

		// Prompts user to choose their method
		final Integer choice = InputUtility.selectMenuOption(sc, Arrays.asList("Select from Customer accounts", "Enter Account number"));
		if (choice == null) {
			System.out.println(InputUtility.ANSI_RED + "\nError: failed to get account-selection choice" + InputUtility.ANSI_RESET);
			return Optional.empty();
		}

		// Casting to enum
		return (choice == 1)
			? Optional.of(AccountSelectMethod.CUSTOMER)
			: Optional.of(AccountSelectMethod.ACCOUNT_NUMBER);
		
	} 
	
	
	// Dialogue for the user to select a Customer Account.
	// Returns null if unsuccessful.
	private static Optional<Account> selectCustomerAccount(
		final Scanner sc,
		final BankingOperations backend
	) throws CustomerNotFoundException, BackendException {

		// Getting Customer ID
		System.out.print( "\tEnter Customer ID: " );
		Integer customerId;

		try {
			customerId = InputUtility.getConditionalInput(
				sc,
				x -> ( x != null && x > 0 ),
				Integer.class,
				false,
				"\nInvalid ID; must be greater than 0"
			);
		} catch ( IllegalArgumentException e ) {
			System.out.println( InputUtility.ANSI_RED + "\n\n" + e.getMessage() + InputUtility.ANSI_RESET );

			// DEBUG
			// e.printStackTrace();

			return Optional.empty();
		}

		// Making sure this Customer exists
		if (backend.getCustomer(customerId).isEmpty()) {
			throw new CustomerNotFoundException("Customer of ID " + customerId + " not found");
		}

		// Getting Accounts
		System.out.println( "\tLoading accounts..." );

		List<Account> accounts;

		try {
			accounts = backend.getAccountsOf( customerId );
		} catch ( BackendException e ) {
			System.out.println( InputUtility.ANSI_RED + "\n" + e.getMessage() + InputUtility.ANSI_RESET );

			// DEBUG
			// System.out.println( "\n" );
			// e.printStackTrace();

			return null;
		}

		// This Customer has no Accounts
		if ( accounts.size() <= 0 ) {
			return Optional.empty();
		}

		// Prompts user to select an account
		System.out.println( "\nSelect an account:" );
		return Optional.of(InputUtility.selectFromList( sc, accounts ));
	}

	
	// Prompts user to select an Account either through
	// a Customer-Account-select menu or Account number
	private static Optional<Account> selectAccount( 
		final Scanner sc, 
		final BankingOperations backend
	) throws CustomerNotFoundException, BackendException {

		return selectAccount(sc, backend, getAccountSelectMethod(sc).orElse(null));
		
	}


	// Prompts user to select an Account using the given method
	private static Optional<Account> selectAccount(
		final Scanner sc, 
		final BankingOperations backend,
		final AccountSelectMethod method
	) throws CustomerNotFoundException, BackendException {

		switch (method) {

			// Selects through a Customer's accounts
			case CUSTOMER:
				return selectCustomerAccount(sc, backend);
			
			// Gets raw Account number
			case ACCOUNT_NUMBER:
				
				System.out.print("\tEnter account number: ");
				return backend.getAccount(InputUtility.getPositiveLong(sc, false));
			
			// Method selection failed
			default:
				return Optional.empty();

		}
		
	}
	

	// Prompts user to select an Account number either through
	// Customer-Account-select menu or direct input
	private static Optional<Long> selectAccountNumber( 
		final Scanner sc, 
		final BankingOperations backend 
	) throws CustomerNotFoundException, BackendException {

		return selectAccountNumber(sc, backend, getAccountSelectMethod(sc).orElse(null));
		
	}
	
	
	// Prompts user to select an Account number using the given method
	private static Optional<Long> selectAccountNumber(
		final Scanner sc,
		final BankingOperations backend,
		final AccountSelectMethod method
	) throws CustomerNotFoundException, BackendException {
		switch (method) {

			// Selects through a Customer's accounts
			case CUSTOMER:
				final Account acc = selectCustomerAccount(sc, backend).orElse(null);

				return ( acc == null )
					? Optional.empty()
					: Optional.of(acc.getNumber());
			
			// Gets raw Account number
			case ACCOUNT_NUMBER:

				System.out.print("\tEnter account number: ");
				final Long n = InputUtility.getPositiveLong(sc, false);
				
				return Optional.of(n);
			
			// Method selection failed
			default:
				return Optional.empty();

		}
	}
	
	
	// Initiates "Deposit Money" dialogue
	private static void makeDeposit( final Scanner sc ) throws CustomerNotFoundException, BackendException {

		// Connecting to backend
		final BankingOperations backend = BankOperations.getInstance();

		// Getting target account 
		Long accNumber = selectAccountNumber(sc, backend).orElse(null);

		// Number is only null after attempting to select accounts of
		// a Customer that doesn't exist
		if (accNumber == null) {
			System.out.println( InputUtility.ANSI_YELLOW + "\nNo account(s) found" + InputUtility.ANSI_RESET );
			return;
		}
		
		// Getting deposit amount
		System.out.print( "\tEnter Amount: " );
		final Double amount = InputUtility.getConditionalInput(
			sc,
			x -> ( x != null && x > 0.0 ),
			Double.class,
			false,
			"\nInvalid amount; must be greater than 0"
		);

		// Making deposit
		try {

			backend.deposit( accNumber, amount );
			System.out.println( InputUtility.ANSI_GREEN + "\nDeposit successful" + InputUtility.ANSI_RESET );

		} catch ( Exception e ) {
			System.out.println( InputUtility.ANSI_RED + "\n" + e.getMessage() + InputUtility.ANSI_RESET );
			
			// DEBUG
			//			System.out.println( "\n" );
			//			e.printStackTrace();
		}

	}


	// Initiates "Withdraw Money" dialogue
	private static void makeWithdrawal( final Scanner sc ) throws CustomerNotFoundException, BackendException {

		// Connecting to backend
		final BankingOperations backend = BankOperations.getInstance();

		// Getting target account 
		Long accNumber = selectAccountNumber(sc, backend).orElse(null);

		// Number is only null after attempting to select accounts of
		// a Customer that doesn't exist
		if (accNumber == null) {
			System.out.println( InputUtility.ANSI_YELLOW + "\nNo account(s) found" + InputUtility.ANSI_RESET );
			return;
		}

		// Getting withdrawal amount
		System.out.print( "\tEnter Amount: " );
		final Double amount = InputUtility.getConditionalInput(
			sc,
			x -> ( x != null && x > 0.0 ),
			Double.class,
			false,
			"\nInvalid amount; must be greater than 0"
		);

		// Making withdrawal
		try {

			backend.withdraw( accNumber, amount );
			System.out.println( InputUtility.ANSI_GREEN + "\nWithdrawal successful" + InputUtility.ANSI_RESET );

		} catch ( Exception e ) {
			System.out.println( InputUtility.ANSI_RED + "\n" + e.getMessage() + InputUtility.ANSI_RESET );
		}

	}


	// Initiates "Check Account Balance" dialogue
	private static void checkAccountBalance( final Scanner sc ) throws CustomerNotFoundException, BackendException {

		final BankingOperations backend = BankOperations.getInstance();
		
		// Getting target account
		final Account acc = selectAccount(sc, backend).orElse(null);
		
		// Catching if no account matching the given info was found
		if (acc == null) {
			System.out.println( InputUtility.ANSI_YELLOW + "\nNo account(s) found" + InputUtility.ANSI_RESET );
			return;
		}

		// Displaying Account info \w balance
		System.out.println();
		final List<String> headers = Arrays.asList( "NUMBER", "TYPE", "BALANCE", "DATE CREATED" );
		final List<Object> row = Arrays.asList(
			acc.getNumber(),
			acc.getAccountType().getValue(),
			"$%.2f".formatted( acc.getBalance() ),
			acc.getDate().toString()
		);

		InputUtility.printTable( headers, Arrays.asList( row ), 20 );

	}

	
	// Initiates "Transfer Money" dialogue
	private static void makeTransfer( final Scanner sc ) throws CustomerNotFoundException, BackendException {

		// Connecting to backend
		final BankingOperations backend = BankOperations.getInstance();

		// Getting selection method
		final AccountSelectMethod method = getAccountSelectMethod(sc).orElse(null);
		if (method == null) {
			System.out.println(InputUtility.ANSI_RED + "\n\tFailed to get account select method" + InputUtility.ANSI_RESET);
			return;
		}
		
		// Getting account numbers
		final List<Long> accNumbers = new ArrayList<>();
		
		for (int i = 0; i < 2; i++) {

			// Display prompt
			if (i == 0) {
				System.out.println(InputUtility.ANSI_YELLOW + "\n\tSelecting sending account" + InputUtility.ANSI_RESET);
			} else {
				System.out.println(InputUtility.ANSI_YELLOW + "\n\tSelecting receiving account" + InputUtility.ANSI_RESET);
			}
			
			// Getting Account number either through Customer select or directly
			final Long accNumber = selectAccountNumber(sc, backend, method).orElse(null);
			
			// TBD checking if account exists here to stop dialogue early?
			// would mean accessing the database more often and isn't strictly necessary
			// because backend.makeTransfer fails if either Account doesn't exist anyway.
			// It'd just be for slightly more informative error message and to not waste user's time
			// on a transfer doomed to fail. 

			// Number is only null after attempting to select accounts of
			// a Customer that doesn't exist
			if (accNumber == null) {
				System.out.println( InputUtility.ANSI_YELLOW + "\nNo account(s) found" + InputUtility.ANSI_RESET );
				System.out.println( InputUtility.ANSI_RED + "Failed to get all accounts; cancelling transfer" + InputUtility.ANSI_RESET );
				return;
			}
			
			accNumbers.add(accNumber);
			
		}
		
		// Catching invalid (self) transfer before touching database
		if ( accNumbers.get(0).equals(accNumbers.get(1)) ) {
			System.out.println( InputUtility.ANSI_RED + "\nInvalid accounts; self-transfer not allowed" + InputUtility.ANSI_RESET );
			return;
		}
		
		// Getting amount to transfer
		System.out.print( "\n\tEnter Amount: " );
		final Double amount = InputUtility.getConditionalInput(
			sc,
			x -> ( x != null && x > 0.0 ),
			Double.class,
			false,
			"\nInvalid amount; must be greater than 0"
		);

		// Performing transfer
		try {
			backend.transfer( accNumbers.get(0), accNumbers.get(1), amount );
			System.out.println( InputUtility.ANSI_GREEN + "\nTransaction successful" + InputUtility.ANSI_RESET );
		} catch ( Exception e ) {
			System.out.println( InputUtility.ANSI_RED + "\n" + e.getMessage() + InputUtility.ANSI_RESET );
		}

	}


	// Initiates "View Transaction History" dialogue
	private static void viewTransactionHistory( final Scanner sc ) throws CustomerNotFoundException, BackendException {

		// Connecting to backend
		final BankingOperations backend = BankOperations.getInstance();

		// Getting target account 
		Long accNumber = selectAccountNumber(sc, backend).orElse(null);
		
		// Number is only null after attempting to select accounts of
		// a Customer that doesn't exist
		if (accNumber == null) {
			System.out.println( InputUtility.ANSI_YELLOW + "\nNo account(s) found" + InputUtility.ANSI_RESET );
			return;
		}
		
		// Getting transactions
		final List<Transaction> transactions;

		try {
			transactions = backend.getTransactionHistory(accNumber);
		} catch (Exception e) {
			System.out.println( 
				InputUtility.ANSI_RED + "\n" + e.getMessage() + InputUtility.ANSI_RESET 
			);
			return;
		}

		// Special display for when the account has 0 transactions
		if (transactions.size() <= 0) {
			System.out.println( 
				InputUtility.ANSI_YELLOW + "\nNo Transactions found" + InputUtility.ANSI_RESET 
			);
			return;
		}
		
		// Displaying history
		final List<String> headers = Arrays.asList("AMOUNT", "TYPE", "DATE", "REFERENCE");
		
		// Converting each transaction to a list
		// of the properties it'll be displayed as
		final List<List<Object>> rows = transactions.stream()
			.map(t -> Arrays.<Object>asList(
				t.getAmount(),
				t.getType(),
				t.getDate(),
				t.getReference()
			))
			.toList();
		
		System.out.println();
		InputUtility.printTable(headers, rows, Arrays.asList(15, 15, 25, 40));
			
	}

	
	// Initiates "View Transaction Summary" dialogue
	private static void viewTransactionSummary( final Scanner sc ) throws CustomerNotFoundException, BackendException {

		// Connecting to backend
		final BankOperations backend = BankOperations.getInstance();

		// Asking user how they'd like to select Transaction
		final int choice = InputUtility.selectMenuOption(sc, Arrays.asList(
			"Select by Transaction ID", 
			"Select by reference string"
		));
		
		// Getting summary
		final TransactionSummary summary;
		
		switch (choice) {
				
			// Selecting by Transaction ID
			case 1:
				
				System.out.print("\tEnter Transaction ID: ");
				final int id = InputUtility.getPositiveInt(sc, false);
				summary = backend.getTransactionSummary(id).orElse(null);
				
				break;

			// Selecting by reference string
			case 2:
				
				System.out.print("\tEnter Transaction reference: ");
				final String ref = InputUtility.getNonEmptyString(sc, false);
				summary = backend.getTransactionSummary(ref).orElse(null);
				
				break;

			default:
				System.out.println(
					InputUtility.ANSI_RED + 
					"\nUnexpected error: menu select returned invalid option " + choice + 
					InputUtility.ANSI_RESET
				);
				return;
				
		}
		
		// No summary was found
		if (summary == null) {
			System.out.println(
				InputUtility.ANSI_YELLOW + 
				"\nNo transaction found" + 
				InputUtility.ANSI_RESET
			);
			return;
		}

		// Displaying as table
		final List<String> headers = Arrays.asList(
			"FROM ID",
			"FROM ACCOUNT",
			"TO ID",
			"TO ACCOUNT",
			"AMOUNT",
			"TYPE",
			"DATE",
			"REFERENCE"
		);

		final List<Object> row = Arrays.asList(
			summary.getFromTransactionId(),
			summary.getFromAccountNumber(),
			summary.getToTransactionId().orElse(null),
			summary.getToAccountNumber().orElse(null),
			summary.getAmount(),
			summary.getType(),
			summary.getDate(),
			summary.getReference()
		);

		System.out.println();
		InputUtility.printTable(
			headers, 
			Arrays.asList(row), 
			Arrays.asList(10, 13, 10, 13, 15, 13, 22, 38)
		);

	}
	
	
	public static void main( String[] args ) {

		// Scanner for user input
		final Scanner sc = new Scanner( System.in );

		// Main menu loop
		int choice = -1;

		while ( choice != 10 ) {

			InputUtility.clearScreen();

			// Printing header /w title
			System.out.println();
			System.out.println( "=======================================" );
			System.out.println( "       BANKING MANAGEMENT SYSTEM" );
			System.out.println( "=======================================" );
			System.out.println();

			// Displaying Options
			choice = InputUtility.selectMenuOption(sc, Arrays.asList(
				"Create Customer",
				"Create Bank Account",
				"View Customer Details",
				"Deposit Money",
				"Withdraw Money",
				"Check Account Balance",
				"Transfer Money",
				"View Transaction History",
				"View Transaction Summary",
				"Exit"
			));

			System.out.println();

			// Performing action
			try {

				switch ( choice ) {

					case 1:
						createCustomer( sc );
						break;

					case 2:
						createAccount( sc );
						break;

					case 3:
						viewCustomerDetails( sc );
						;
						break;

					case 4:
						makeDeposit( sc );
						break;

					case 5:
						makeWithdrawal( sc );
						break;

					case 6:
						checkAccountBalance( sc );
						;
						break;

					case 7:
						makeTransfer( sc );
						;
						break;

					case 8:
						viewTransactionHistory( sc );
						break;

					case 9:
						viewTransactionSummary(sc);
						break;
					
					case 10:
						break;

					default:
						System.err.println( "\nInvalid input" );
						sc.nextLine();

				}

			} catch ( Exception e ) {
				System.out.println(
					InputUtility.ANSI_RED + "\n" + 
					e.getMessage() + 
					InputUtility.ANSI_RESET
				);

				// DEBUG
				//e.printStackTrace();
			}
			
			// Prompts to continue so any output
			// by the action isn't overwritten immediately
			if ( choice != 10 ) {

				System.out.print( "\nPress ENTER to continue" );
				sc.nextLine();

			}

		}

		System.out.println( "\nExiting Program" );
	}

}

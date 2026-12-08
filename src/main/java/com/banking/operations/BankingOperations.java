package com.banking.operations;

import java.util.List;
import java.util.Optional;

import com.banking.exception.BackendException;
import com.banking.exception.InsufficientBalanceException;
import com.banking.exception.InvalidAccountException;
import com.banking.exception.SelfTransferException;
import com.banking.model.Account;
import com.banking.model.Customer;
import com.banking.model.Transaction;
import com.banking.model.TransactionSummary;

/**
 * Defines backend banking operations
 */
public interface BankingOperations {

	/**
	 * Creates a new Customer.
	 * 
	 * @param  c                    Incoming Customer data
	 * @throws NullPointerException If provided Customer is null
	 */
	void createCustomer( final Customer c ) throws NullPointerException, BackendException;


	/**
	 * Returns the full info for the Customer with the given ID or {@code null} if
	 * no match is found.
	 * 
	 * @param  customerId Target Customer ID
	 * @return            Customer data or null on ID miss
	 */
	Optional<Customer> getCustomer( int customerId ) throws BackendException;


	/**
	 * Creates a new Customer Account and returns its generated Account number.
	 * 
	 * @param  a                    	Incoming Account info
	 * @throws NullPointerException 	If argument is null
	 * @throws InvalidAccountException	If given account has errors like a non-zero balance
	 * @throws BackendException     	For all other Exceptions
	 */
	long createAccount( final Account a ) throws NullPointerException, InvalidAccountException, BackendException;


	/**
	 * Returns the full info of a Customer's Account.
	 * 
	 * @param  customerId       Target Customer ID
	 * @param  accountNumber    Target Account number
	 * @throws BackendException For all exceptions
	 */
	Optional<Account> getAccount( long accountNumber ) throws BackendException;

	
	/**
	 * Returns all Accounts with the given Customer ID.
	 * 
	 * @param  customerId               Target Customer ID
	 * @throws IllegalArgumentException if Customer ID isn't greater than 0
	 * @throws BackendException         For all other exceptions
	 */
	List<Account> getAccountsOf( int customerId ) throws IllegalArgumentException, BackendException;


	/**
	 * Returns all Accounts with the given Customer ID.
	 * 
	 * @param  c                    Customer whose accounts are returned
	 * @throws NullPointerException If given Customer is null
	 * @throws BackendException     For all other Exceptions
	 */
	List<Account> getAccountsOf( final Customer c ) throws NullPointerException, BackendException;


	/**
	 * Searches for the Account matching the given Customer ID and Account number
	 * and makes a deposit into it.
	 * 
	 * @param  accountNumber            Target Account number
	 * @param  amount                   Amount to deposit
	 * @throws IllegalArgumentException If deposit amount is less than 0
	 * @throws InvalidAccountException	If target Account doesn't exist
	 * @throws BackendException         For all exceptions
	 */
	void deposit(
		long accountNumber,
		double amount
	) throws IllegalArgumentException, InvalidAccountException, BackendException;


	/**
	 * Makes a deposit into the given Account.
	 * 
	 * @param  a                        Target Account
	 * @param  amount                   Amount to deposit
	 * @throws NullPointerException     If provided account is null
	 * @throws IllegalArgumentException If deposit amount is less than 0
	 * @throws InvalidAccountException	If target Account doesn't exist
	 * @throws BackendException         For all otherexceptions
	 */
	void deposit(
		final Account a,
		double amount
	) throws NullPointerException, IllegalArgumentException, InvalidAccountException, BackendException;


	/**
	 * Searches for the Account matching the given Customer ID and Account number
	 * and makes a withdrawal.
	 * 
	 * @param  accountNumber                Target Account number
	 * @param  amount                       Amount to withdraw
	 * @throws InsufficientBalanceException If target account has less balance than
	 *                                      the withdrawal amount
	 * @throws InvalidAccountException		If Account of the given number does not exist
	 * @throws BackendException             For all other Exceptions
	 */
	void withdraw(
		long accountNumber,
		double amount
	) throws InsufficientBalanceException, InvalidAccountException, BackendException;


	/**
	 * Makes a withdrawal into the given Account.
	 * 
	 * @param  a                            Target Account
	 * @param  amount                       Amount to withdraw
	 * @throws NullPointerException         If given Account is null
	 * @throws InsufficientBalanceException If target account has less balance than
	 *                                      the withdrawal amount
	 * @throws InvalidAccountException		If Account of the given number does not exist
	 * @throws BackendException             For all other Exceptions
	 */
	void withdraw(
		final Account a,
		double amount
	) throws NullPointerException, InsufficientBalanceException, InvalidAccountException, BackendException;


	/**
	 * Searches for 2 Accounts and makes a transfer from the former to the latter.
	 * The entire process fails, preventing any change to either account, if 1) one
	 * or more accounts do not exist 2) "from" account has insufficient funds or 3)
	 * an unexpected error occurs during the transfer.
	 * 
	 * @param  fromAccountNumber            number of the sending Account
	 * @param  toAccountNumber              number of receiving Account
	 * @param  amount                       Amount to transfer
	 * @throws InsufficientBalanceException If sending Account does not have enough
	 *                                      funds to transfer
	 * @throws InvalidAccountException		If sending account doesn't exist
	 * @throws SelfTransferException		If sending and receiving Account are the same
	 * @throws IllegalArgumentException     If transfer amount is not greater than 0
	 * @throws BackendException             For all other Exceptions
	 */
	void transfer(
		long fromAccountNumber,
		long toAccountNumber,
		double amount
	) throws InsufficientBalanceException, SelfTransferException, InvalidAccountException, IllegalArgumentException, BackendException;


	/**
	 * Transfers funds from one Account to another. The entire process fails,
	 * preventing any change to either account, if 1) one or more accounts do not
	 * exist 2) "from" account has insufficient funds or 3) an unexpected error
	 * occurs during the transfer.
	 * 
	 * @param  from
	 * @param  to
	 * @param  amount                       Amount to transfer
	 * @throws InsufficientBalanceException If sending Account does not have enough
	 *                                      funds to transfer
	 * @throws NullPointerException         If either Account is null
	 * @throws SelfTransferException		If sending and receiving Account are the same
	 * @throws InvalidAccountException		If sending account doesn't exist
	 * @throws IllegalArgumentException     If transfer amount is not greater than 0
	 * @throws BackendException             For all other Exceptions
	 */
	void transfer(
		Account from,
		Account to,
		double amount
	) throws InsufficientBalanceException, NullPointerException, SelfTransferException, InvalidAccountException, IllegalArgumentException, BackendException;


	/**
	 * Returns all Transactions associated with the given Account number. May return an
	 * empty list.
	 * 
	 * @param  accNumber       				Target Account number
	 * @throws IllegalArgumentException		If number is <= 0
	 * @throws BackendException 			For all exceptions
	 */
	List<Transaction> getTransactionHistory( long accNumber ) throws IllegalArgumentException, BackendException;


	/**
	 * Returns all Transactions associated with the given Account. May return an
	 * empty list.
	 * 
	 * @param acc 					Target Account
	 * @throws NullPointerException	If given Account is null
	 * @throws BackendException 	For all exceptions
	 */
	List<Transaction> getTransactionHistory( final Account acc ) throws NullPointerException, BackendException;
	

	/**
	 * Returns the Transaction matching the given ID.
	 * 
	 * @param transId 						Target transaction ID
	 * @throws IllegalArgumentException		If given ID is <= 0
	 * @throws BackendException				For all other exceptions
	 */
	Optional<Transaction> getTransaction( final int transId ) throws IllegalArgumentException, BackendException;
	

	/**
	 * Returns all Transactions matching the given reference String.
	 * This will return between 0 and 2 transactions (inclusive).
	 * 
	 * @param ref						Target reference string
	 * @throws NullPointerException		If given String is null
	 * @throws BackendException			For all other exceptions
	 */
	List<Transaction> getTransactions( final String ref ) throws NullPointerException, BackendException;


	/**
	 * Returns a {@link TransactionSummary} matching the given {@link Transaction} ID.
	 * 
	 * @param transId						Target Transaction ID
	 * @throws IllegalArgumentException		If given ID is <= 0
	 * @throws BackendException				For all other Exceptions
	 */
	Optional<TransactionSummary> getTransactionSummary( final int transId ) throws IllegalArgumentException, BackendException;
	
	
	/**
	 * Returns a {@link TransactionSummary} matching the given {@link Transaction} reference.
	 * 
	 * @param ref						Target reference String
	 * @throws NullPointerException		If given reference is null
	 * @throws BackendException			For all other Exceptions
	 */
	Optional<TransactionSummary> getTransactionSummary( final String ref ) throws NullPointerException, BackendException;
	
}

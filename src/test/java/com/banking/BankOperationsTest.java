package com.banking;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;
import org.junit.jupiter.api.Test;

import com.banking.model.Account;
import com.banking.model.Customer;
import com.banking.model.Transaction;
 
public class BankOperationsTest {

     public BankOperationsTest() {
    }

    /**
     * Test of getInstance method, of class BankOperations.
     */
    @Test
    public void testGetInstance() throws Exception {
        System.out.println("getInstance");
        BankOperations expResult = null;
        BankOperations result = BankOperations.getInstance();
        assertEquals(expResult, result);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of createCustomer method, of class BankOperations.
     */
    @Test
    public void testCreateCustomer() throws Exception {
        System.out.println("createCustomer");
        Customer c = null;
        BankOperations instance = null;
        instance.createCustomer(c);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of getCustomer method, of class BankOperations.
     */
    @Test
    public void testGetCustomer() throws Exception {
        System.out.println("getCustomer");
        int customerId = 0;
        BankOperations instance = null;
        Customer expResult = null;
        Customer result = instance.getCustomer(customerId).orElse(null);
        assertEquals(expResult, result);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of createAccount method, of class BankOperations.
     */
    @Test
    public void testCreateAccount() throws Exception {
        System.out.println("createAccount");
        Account a = null;
        BankOperations instance = null;
        long expResult = 0L;
        long result = instance.createAccount(a);
        assertEquals(expResult, result);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of getAccount method, of class BankOperations.
     */
    @Test
    public void testGetAccount() throws Exception {
        System.out.println("getAccount");
        long accountNumber = 0L;
        BankOperations instance = null;
        Account expResult = null;
        Account result = instance.getAccount(accountNumber).orElse(null);
        assertEquals(expResult, result);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of getAccountsOf method, of class BankOperations.
     */
    @Test
    public void testGetAccountsOf_int() throws Exception {
        System.out.println("getAccountsOf");
        int customerId = 0;
        BankOperations instance = null;
        List<Account> expResult = null;
        List<Account> result = instance.getAccountsOf(customerId);
        assertEquals(expResult, result);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of getAccountsOf method, of class BankOperations.
     */
    @Test
    public void testGetAccountsOf_Customer() throws Exception {
        System.out.println("getAccountsOf");
        Customer c = null;
        BankOperations instance = null;
        List<Account> expResult = null;
        List<Account> result = instance.getAccountsOf(c);
        assertEquals(expResult, result);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of deposit method, of class BankOperations.
     */
    @Test
    public void testDeposit_long_double() throws Exception {
        System.out.println("deposit");
        long accountNumber = 0L;
        double amount = 0.0;
        BankOperations instance = null;
        instance.deposit(accountNumber, amount);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of deposit method, of class BankOperations.
     */
    @Test
    public void testDeposit_Account_double() throws Exception {
        System.out.println("deposit");
        Account a = null;
        double amount = 0.0;
        BankOperations instance = null;
        instance.deposit(a, amount);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of withdraw method, of class BankOperations.
     */
    @Test
    public void testWithdraw_long_double() throws Exception {
        System.out.println("withdraw");
        long accountNumber = 0L;
        double amount = 0.0;
        BankOperations instance = null;
        instance.withdraw(accountNumber, amount);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of withdraw method, of class BankOperations.
     */
    @Test
    public void testWithdraw_Account_double() throws Exception {
        System.out.println("withdraw");
        Account a = null;
        double amount = 0.0;
        BankOperations instance = null;
        instance.withdraw(a, amount);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of transfer method, of class BankOperations.
     */
    @Test
    public void testTransfer_3args_1() throws Exception {
        System.out.println("transfer");
        long fromAccountNumber = 0L;
        long toAccountNumber = 0L;
        double amount = 0.0;
        BankOperations instance = null;
        instance.transfer(fromAccountNumber, toAccountNumber, amount);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of transfer method, of class BankOperations.
     */
    @Test
    public void testTransfer_3args_2() throws Exception {
        System.out.println("transfer");
        Account from = null;
        Account to = null;
        double amount = 0.0;
        BankOperations instance = null;
        instance.transfer(from, to, amount);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of getTransactionHistory method, of class BankOperations.
     */
    @Test
    public void testGetTransactionHistory_long() throws Exception {
        System.out.println("getTransactionHistory");
        long accNumber = 0L;
        BankOperations instance = null;
        List<Transaction> expResult = null;
        List<Transaction> result = instance.getTransactionHistory(accNumber);
        assertEquals(expResult, result);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of getTransactionHistory method, of class BankOperations.
     */
    @Test
    public void testGetTransactionHistory_Account() throws Exception {
        System.out.println("getTransactionHistory");
        Account acc = null;
        BankOperations instance = null;
        List<Transaction> expResult = null;
        List<Transaction> result = instance.getTransactionHistory(acc);
        assertEquals(expResult, result);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

}
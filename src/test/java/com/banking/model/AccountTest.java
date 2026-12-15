package com.banking.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.sql.Date;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.banking.enums.AccountType;

class AccountTest {

    // Checks that the full constructor stores each account property.
    @Test
    void fullConstructorStoresAllProperties() {
        Date date = Date.valueOf("2024-03-15");
        Account account = new Account(1234567890L, 42, AccountType.SAVINGS, 1250.75, date);

        assertEquals(1234567890L, account.getNumber());
        assertEquals(42, account.getCustomerId());
        assertEquals(AccountType.SAVINGS, account.getAccountType());
        assertEquals(1250.75, account.getBalance(), 0.000001);
        assertEquals(date, account.getDate());
    }

    // Checks that the default constructor leaves properties at their Java defaults.
    @Test
    void defaultConstructorLeavesPropertiesAtDefaults() {
        Account account = new Account();

        assertEquals(0L, account.getNumber());
        assertEquals(0, account.getCustomerId());
        assertNull(account.getAccountType());
        assertEquals(0.0, account.getBalance(), 0.000001);
        assertNull(account.getDate());
    }

    // Checks that the convenience constructor records its arguments and today's date.
    @Test
    void convenienceConstructorStoresPropertiesAndUsesToday() {
        Account account = new Account(7, AccountType.CURRENT, 88.25);

        assertEquals(7, account.getCustomerId());
        assertEquals(AccountType.CURRENT, account.getAccountType());
        assertEquals(88.25, account.getBalance(), 0.000001);
        assertEquals(Date.valueOf(LocalDate.now()), account.getDate());
    }

    // Checks that the constructor with an explicit date preserves the supplied date.
    @Test
    void constructorWithDateStoresProperties() {
        Date date = Date.valueOf("2020-01-02");
        Account account = new Account(9, AccountType.SAVINGS, 30.5, date);

        assertEquals(9, account.getCustomerId());
        assertEquals(AccountType.SAVINGS, account.getAccountType());
        assertEquals(30.5, account.getBalance(), 0.000001);
        assertEquals(date, account.getDate());
    }

    // Checks that every available account setter updates the corresponding getter value.
    @Test
    void settersUpdateProperties() {
        Account account = new Account();
        Date date = Date.valueOf("2023-08-09");

        account.setAccountType(AccountType.CURRENT);
        account.setBalance(99.95);
        account.setDate(date);

        assertEquals(AccountType.CURRENT, account.getAccountType());
        assertEquals(99.95, account.getBalance(), 0.000001);
        assertEquals(date, account.getDate());
    }
}

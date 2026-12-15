package com.banking.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Timestamp;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.banking.enums.TransactionType;

class TransactionTest {

    // Checks that the full constructor stores the transaction ID and every other property.
    @Test
    void fullConstructorStoresAllProperties() {
        Timestamp date = Timestamp.valueOf("2024-05-06 07:08:09");
        Transaction transaction = new Transaction(
                17, 9876543210L, TransactionType.TRANSFER, 425.5, "transfer-17", date);

        assertEquals(17, transaction.getId());
        assertEquals(9876543210L, transaction.getAccountNumber());
        assertEquals(TransactionType.TRANSFER, transaction.getType());
        assertEquals(425.5, transaction.getAmount(), 0.000001);
        assertEquals("transfer-17", transaction.getReference());
        assertEquals(date, transaction.getDate());
    }

    // Checks that the constructor with an explicit date stores all supplied transaction details.
    @Test
    void constructorWithDateStoresProperties() {
        Timestamp date = Timestamp.valueOf("2022-10-11 12:13:14");
        Transaction transaction = new Transaction(
                123L, TransactionType.DEPOSIT, 100.25, "deposit-1", date);

        assertEquals(0, transaction.getId());
        assertEquals(123L, transaction.getAccountNumber());
        assertEquals(TransactionType.DEPOSIT, transaction.getType());
        assertEquals(100.25, transaction.getAmount(), 0.000001);
        assertEquals("deposit-1", transaction.getReference());
        assertEquals(date, transaction.getDate());
    }

    // Checks that the convenience constructor stores its arguments and assigns a current timestamp.
    @Test
    void convenienceConstructorStoresPropertiesAndUsesCurrentTime() {
        Instant beforeConstruction = Instant.now();
        Transaction transaction = new Transaction(
                456L, TransactionType.WITHDRAWAL, 35.75, "withdrawal-1");
        Instant afterConstruction = Instant.now();

        assertEquals(0, transaction.getId());
        assertEquals(456L, transaction.getAccountNumber());
        assertEquals(TransactionType.WITHDRAWAL, transaction.getType());
        assertEquals(35.75, transaction.getAmount(), 0.000001);
        assertEquals("withdrawal-1", transaction.getReference());
        assertTrue(!transaction.getDate().toInstant().isBefore(beforeConstruction));
        assertTrue(!transaction.getDate().toInstant().isAfter(afterConstruction));
    }

    // Checks that every available transaction setter updates the corresponding getter value.
    @Test
    void settersUpdateProperties() {
        Transaction transaction = new Transaction(
                1L, TransactionType.DEPOSIT, 1.0, "initial", Timestamp.valueOf("2020-01-01 00:00:00"));
        Timestamp date = Timestamp.valueOf("2021-02-03 04:05:06");

        transaction.setAccountNumber(7654321L);
        transaction.setType(TransactionType.TRANSFER);
        transaction.setAmount(210.4);
        transaction.setReference("updated-reference");
        transaction.setDate(date);

        assertEquals(7654321L, transaction.getAccountNumber());
        assertEquals(TransactionType.TRANSFER, transaction.getType());
        assertEquals(210.4, transaction.getAmount(), 0.000001);
        assertEquals("updated-reference", transaction.getReference());
        assertEquals(date, transaction.getDate());
    }
}

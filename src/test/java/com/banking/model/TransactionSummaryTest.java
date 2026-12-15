package com.banking.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.Timestamp;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.banking.enums.TransactionType;

class TransactionSummaryTest {

    // Checks that the constructor stores each property and wraps present transfer details.
    @Test
    void constructorStoresPropertiesAndPresentOptionalValues() {
        Timestamp date = Timestamp.valueOf("2024-04-03 02:01:00");
        TransactionSummary summary = new TransactionSummary(
                11, 123456789L, 12, 987654321L, 250.75,
                TransactionType.TRANSFER, "transfer-group", date);

        assertEquals(11, summary.getFromTransactionId());
        assertEquals(123456789L, summary.getFromAccountNumber());
        assertEquals(Optional.of(12), summary.getToTransactionId());
        assertEquals(Optional.of(987654321L), summary.getToAccountNumber());
        assertEquals(250.75, summary.getAmount(), 0.000001);
        assertEquals(TransactionType.TRANSFER, summary.getType());
        assertEquals("transfer-group", summary.getReference());
        assertEquals(date, summary.getDate());
    }

    // Checks that a summary without transfer destinations represents them as empty optionals.
    @Test
    void constructorMapsNullTransferDetailsToEmptyOptionals() {
        TransactionSummary summary = new TransactionSummary(
                21, 555L, null, null, 18.0,
                TransactionType.DEPOSIT, "deposit-group", Timestamp.valueOf("2023-01-01 00:00:00"));

        assertEquals(Optional.empty(), summary.getToTransactionId());
        assertEquals(Optional.empty(), summary.getToAccountNumber());
    }

    // Checks that every summary setter updates the corresponding getter value.
    @Test
    void settersUpdateProperties() {
        TransactionSummary summary = new TransactionSummary(
                1, 2L, 3, 4L, 5.0,
                TransactionType.DEPOSIT, "initial", Timestamp.valueOf("2020-01-01 00:00:00"));
        Timestamp date = Timestamp.valueOf("2022-02-02 02:02:02");

        summary.setFromTransactionId(31);
        summary.setFromAccountNumber(32L);
        summary.setToTransactionId(33);
        summary.setToAccountNumber(34L);
        summary.setAmount(35.5);
        summary.setType(TransactionType.WITHDRAWAL);
        summary.setReference("updated");
        summary.setDate(date);

        assertEquals(31, summary.getFromTransactionId());
        assertEquals(32L, summary.getFromAccountNumber());
        assertEquals(Optional.of(33), summary.getToTransactionId());
        assertEquals(Optional.of(34L), summary.getToAccountNumber());
        assertEquals(35.5, summary.getAmount(), 0.000001);
        assertEquals(TransactionType.WITHDRAWAL, summary.getType());
        assertEquals("updated", summary.getReference());
        assertEquals(date, summary.getDate());
    }

    // Checks that assigning a null destination transaction ID resets its optional to empty.
    @Test
    void nullTransactionIdSetterProducesEmptyOptional() {
        TransactionSummary summary = new TransactionSummary(
                1, 2L, 3, 4L, 5.0,
                TransactionType.TRANSFER, "initial", Timestamp.valueOf("2020-01-01 00:00:00"));

        summary.setToTransactionId(null);

        assertEquals(Optional.empty(), summary.getToTransactionId());
    }

    // Checks that assigning a null destination account number resets its optional to empty.
    @Test
    void nullAccountNumberSetterProducesEmptyOptional() {
        TransactionSummary summary = new TransactionSummary(
                1, 2L, 3, 4L, 5.0,
                TransactionType.TRANSFER, "initial", Timestamp.valueOf("2020-01-01 00:00:00"));

        summary.setToAccountNumber(null);

        assertEquals(Optional.empty(), summary.getToAccountNumber());
    }
}

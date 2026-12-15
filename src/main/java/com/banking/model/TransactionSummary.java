package com.banking.model;

import java.sql.Timestamp;
import java.util.Optional;

import com.banking.enums.TransactionType;

public class TransactionSummary {

    public static final String VIEW = "vw_transaction_summaries";
    

    private int fromTransactionId;
    private long fromAccountNumber;
    private Optional<Integer> toTransactionId;
    private Optional<Long> toAccountNumber;
    private double amount;
    private TransactionType type;
    private String reference;
    private Timestamp date;

    
    public TransactionSummary(
        int fromTransactionId, 
        long fromAccountNumber, 
        Integer toTransactionId, 
        Long toAccountNumber, 
        double amount, 
        TransactionType type,
        String reference, 
        Timestamp date
    ) {
        
        this.amount = amount;
        this.date = date;
        this.fromAccountNumber = fromAccountNumber;
        this.fromTransactionId = fromTransactionId;
        this.reference = reference;
        
        this.toAccountNumber = (toAccountNumber == null) 
            ? Optional.empty() 
            : Optional.of(toAccountNumber);

        this.toTransactionId = (toTransactionId == null) 
            ? Optional.empty() 
            : Optional.of(toTransactionId);

        this.type = type;
    }

    public int getFromTransactionId() {
        return fromTransactionId;
    }

    public void setFromTransactionId(int fromTransactionId) {
        this.fromTransactionId = fromTransactionId;
    }

    public long getFromAccountNumber() {
        return fromAccountNumber;
    }

    public void setFromAccountNumber(long fromAccountNumber) {
        this.fromAccountNumber = fromAccountNumber;
    }

    public Optional<Integer> getToTransactionId() {
        return toTransactionId;
    }

    public void setToTransactionId(Integer toTransactionId) {
        this.toTransactionId = (toTransactionId != null)
            ? Optional.of(toTransactionId)
            : Optional.empty();
    }

    public Optional<Long> getToAccountNumber() {
        return toAccountNumber;
    }

    public void setToAccountNumber(Long toAccountNumber) {
        this.toAccountNumber = (toAccountNumber != null)
            ? Optional.of(toAccountNumber)
            : Optional.empty();
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public TransactionType getType() {
        return type;
    }

    public void setType(TransactionType type) {
        this.type = type;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public Timestamp getDate() {
        return date;
    }

    public void setDate(Timestamp date) {
        this.date = date;
    }

}


package com.example.bank.dto;

public class TransactionResult {

    private String message;
    private String accountNumber;
    private double amount;
    private double balance;

    public TransactionResult() {
    }

    public TransactionResult(
            String message,
            String accountNumber,
            double amount,
            double balance) {

        this.message = message;
        this.accountNumber = accountNumber;
        this.amount = amount;
        this.balance = balance;
    }

    public String getMessage() {
        return message;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public double getAmount() {
        return amount;
    }

    public double getBalance() {
        return balance;
    }
}

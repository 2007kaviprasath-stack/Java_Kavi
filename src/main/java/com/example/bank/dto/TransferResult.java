
package com.example.bank.dto;

public class TransferResult {

    private String message;
    private String fromAccount;
    private String toAccount;
    private double amount;
    private double fromBalance;
    private double toBalance;

    public TransferResult() {
    }

    public TransferResult(
            String message,
            String fromAccount,
            String toAccount,
            double amount,
            double fromBalance,
            double toBalance) {

        this.message = message;
        this.fromAccount = fromAccount;
        this.toAccount = toAccount;
        this.amount = amount;
        this.fromBalance = fromBalance;
        this.toBalance = toBalance;
    }

    public String getMessage() {
        return message;
    }

    public String getFromAccount() {
        return fromAccount;
    }

    public String getToAccount() {
        return toAccount;
    }

    public double getAmount() {
        return amount;
    }

    public double getFromBalance() {
        return fromBalance;
    }

    public double getToBalance() {
        return toBalance;
    }
}

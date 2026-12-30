package com.example.bank;


import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Account {

    private static int counter = 1000;

    private final String accountNumber;
    protected double balance;
    private final Customer customer;
    private final List<Transaction> transactions = new ArrayList<>();

    // Normal account creation
    protected Account(Customer customer, double initialDeposit) {
        this.accountNumber = "ACC" + (++counter);
        this.customer = customer;
        this.balance = initialDeposit;

        addTransaction(
            TransactionType.DEPOSIT,
            initialDeposit,
            "Initial deposit"
        );
    }

    // Account restoration from MySQL
    protected Account(String accountNumber, Customer customer, double balance) {
        this.accountNumber = accountNumber;
        this.customer = customer;
        this.balance = balance;
    }

    // Restore an account with its transaction history
    public static Account rehydrate(
            AccountType type,
            String accountNumber,
            Customer customer,
            double balance,
            double overdraft,
            List<Transaction> transactions) {

        Account account;

        switch (type) {
            case SAVINGS:
                account = new SavingsAccount(accountNumber, customer, balance);
                break;

            case CURRENT:
                account = new CurrentAccount(
                    accountNumber, customer, balance, overdraft
                );
                break;

            default:
                throw new IllegalArgumentException("Unknown account type");
        }

        account.transactions.addAll(transactions);
        syncCounterFrom(accountNumber);

        return account;
    }

    // Synchronize account number counter
    public static void syncCounterFrom(String accountNumber) {
        if (accountNumber == null || !accountNumber.startsWith("ACC")) {
            return;
        }

        try {
            int number = Integer.parseInt(accountNumber.substring(3));

            if (number > counter) {
                counter = number;
            }
        } catch (NumberFormatException ignored) {
        }
    }

    public void deposit(double amount) {
        validateAmount(amount);
        balance += amount;

        addTransaction(
            TransactionType.DEPOSIT,
            amount,
            "Deposit"
        );
    }

    public abstract void withdraw(double amount)
            throws InsufficientFundsException;

    protected void addTransaction(
            TransactionType type, double amount, String desc) {

        transactions.add(new Transaction(
            accountNumber, type, amount, balance, desc
        ));
    }

    protected void validateAmount(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public double getBalance() {
        return balance;
    }

    public Customer getCustomer() {
        return customer;
    }

    public List<Transaction> getTransactions() {
        return Collections.unmodifiableList(transactions);
    }

    public abstract AccountType getType();

    @Override
    public String toString() {
        return String.format(
            "%-10s | %-15s | Owner: %-20s | Balance: %10.2f",
            accountNumber,
            getClass().getSimpleName(),
            customer.getName(),
            balance
        );
    }
}


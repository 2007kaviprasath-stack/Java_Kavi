
package com.example.bank.jpa;

import com.example.bank.Account;
import com.example.bank.AccountType;
import com.example.bank.Customer;
import com.example.bank.CurrentAccount;
import com.example.bank.SavingsAccount;
import com.example.bank.Transaction;

import com.example.bank.jpa.entity.AccountEntity;
import com.example.bank.jpa.entity.CurrentAccountEntity;
import com.example.bank.jpa.entity.SavingsAccountEntity;
import com.example.bank.jpa.entity.TransactionEntity;
import com.example.bank.jpa.entity.UserEntity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class BankMapper {

    private BankMapper() {
        // Utility class
    }

    // ==========================================
    // CUSTOMER MAPPING
    // ==========================================

    public static UserEntity toUserEntity(Customer customer) {

        if (customer == null) {
            return null;
        }

        UserEntity entity = new UserEntity();

        entity.setId(customer.getId());
        entity.setName(customer.getName());
        entity.setEmail(customer.getEmail());

        return entity;
    }

    public static Customer toCustomer(UserEntity entity) {

        if (entity == null) {
            return null;
        }

        return new Customer(
            entity.getId(),
            entity.getName(),
            entity.getEmail()
        );
    }

    // ==========================================
    // ACCOUNT MAPPING: DOMAIN TO JPA
    // ==========================================

    public static AccountEntity toAccountEntity(Account account) {

        if (account == null) {
            return null;
        }

        AccountEntity entity;

        if (account instanceof SavingsAccount) {

            entity = new SavingsAccountEntity();

        } else if (account instanceof CurrentAccount) {

            CurrentAccountEntity currentEntity =
                new CurrentAccountEntity();

            CurrentAccount currentAccount =
                (CurrentAccount) account;

            currentEntity.setOverdraftLimit(
                currentAccount.getOverdraftLimit()
            );

            entity = currentEntity;

        } else {

            throw new IllegalArgumentException(
                "Unsupported account type: "
                + account.getClass().getName()
            );
        }

        entity.setAccountNumber(account.getAccountNumber());

        entity.setCustomer(
            toUserEntity(account.getCustomer())
        );

        entity.setBalance(account.getBalance());

        // Map transaction history
        List<TransactionEntity> transactionEntities =
            new ArrayList<>();

        for (Transaction transaction : account.getTransactions()) {

            TransactionEntity txEntity =
                new TransactionEntity();

            txEntity.setAccount(entity);
            txEntity.setType(transaction.getType());
            txEntity.setAmount(transaction.getAmount());
            txEntity.setBalanceAfter(
                transaction.getBalanceAfter()
            );
            txEntity.setDescription(
                transaction.getDescription()
            );
            txEntity.setCreatedAt(
                transaction.getTimestamp()
            );

            transactionEntities.add(txEntity);
        }

        entity.setTransactions(transactionEntities);

        return entity;
    }

    // ==========================================
    // ACCOUNT MAPPING: JPA TO DOMAIN
    // ==========================================

    public static Account toAccount(AccountEntity entity) {

        if (entity == null) {
            return null;
        }

        Customer customer = toCustomer(
            entity.getCustomer()
        );

        List<Transaction> transactions =
            new ArrayList<>();

        if (entity.getTransactions() != null) {

            for (TransactionEntity txEntity :
                    entity.getTransactions()) {

                LocalDateTime timestamp =
                    txEntity.getCreatedAt();

                if (timestamp == null) {
                    timestamp = LocalDateTime.now();
                }

                Transaction transaction = new Transaction(
                    entity.getAccountNumber(),
                    txEntity.getType(),
                    txEntity.getAmount(),
                    txEntity.getBalanceAfter(),
                    txEntity.getDescription(),
                    timestamp
                );

                transactions.add(transaction);
            }
        }

        AccountType accountType;
        double overdraftLimit = 0.0;

        if (entity instanceof SavingsAccountEntity) {

            accountType = AccountType.SAVINGS;

        } else if (entity instanceof CurrentAccountEntity) {

            accountType = AccountType.CURRENT;

            CurrentAccountEntity currentEntity =
                (CurrentAccountEntity) entity;

            overdraftLimit =
                currentEntity.getOverdraftLimit();

        } else {

            throw new IllegalArgumentException(
                "Unknown account entity type: "
                + entity.getClass().getName()
            );
        }

        return Account.rehydrate(
            accountType,
            entity.getAccountNumber(),
            customer,
            entity.getBalance(),
            overdraftLimit,
            transactions
        );
    }

    // ==========================================
    // UPDATE EXISTING JPA ACCOUNT
    // ==========================================

    public static void updateAccountEntity(
            Account account,
            AccountEntity entity) {

        if (account == null || entity == null) {
            throw new IllegalArgumentException(
                "Account and entity cannot be null"
            );
        }

        entity.setBalance(account.getBalance());

        if (entity instanceof CurrentAccountEntity
                && account instanceof CurrentAccount) {

            CurrentAccountEntity currentEntity =
                (CurrentAccountEntity) entity;

            CurrentAccount currentAccount =
                (CurrentAccount) account;

            currentEntity.setOverdraftLimit(
                currentAccount.getOverdraftLimit()
            );
        }
    }
}

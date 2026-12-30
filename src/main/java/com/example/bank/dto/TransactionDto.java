
package com.example.bank.dto;

import com.example.bank.Transaction;
import com.example.bank.jpa.entity.TransactionEntity;

public class TransactionDto {

    private String id;
    private String accountNumber;
    private String type;
    private double amount;
    private double balanceAfter;
    private String description;
    private String createdAt;

    public TransactionDto() {
    }

    public static TransactionDto from(
            Transaction transaction,
            String accountNumber,
            int index) {

        TransactionDto dto = new TransactionDto();

        dto.id = "TXN" + String.format("%03d", index + 1);
        dto.accountNumber = accountNumber;
        dto.type = transaction.getType().name();
        dto.amount = transaction.getAmount();
        dto.balanceAfter = transaction.getBalanceAfter();
        dto.description = transaction.getDescription();
        dto.createdAt = transaction.getTimestamp().toString();

        return dto;
    }

    public static TransactionDto fromEntity(TransactionEntity entity) {
        TransactionDto dto = new TransactionDto();

        dto.id = entity.getId() != null
                ? "TXN" + String.format("%03d", entity.getId())
                : "TXN000";
        dto.accountNumber = entity.getAccount() != null
                ? entity.getAccount().getAccountNumber()
                : null;
        dto.type = entity.getType().name();
        dto.amount = entity.getAmount();
        dto.balanceAfter = entity.getBalanceAfter();
        dto.description = entity.getDescription();
        dto.createdAt = entity.getCreatedAt() != null
                ? entity.getCreatedAt().toString()
                : null;

        return dto;
    }

    public String getId() {
        return id;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getType() {
        return type;
    }

    public double getAmount() {
        return amount;
    }

    public double getBalanceAfter() {
        return balanceAfter;
    }

    public String getDescription() {
        return description;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}

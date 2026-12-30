
package com.example.bank.dto;

import com.example.bank.Account;
import com.example.bank.CurrentAccount;

public class AccountDto {

    private String accountNumber;
    private String customerId;
    private String accountType;
    private double balance;
    private double overdraftLimit;
    private String customerName;
    private String customerEmail;

    public AccountDto() {
    }

    public static AccountDto from(Account account) {

        AccountDto dto = new AccountDto();

        dto.accountNumber = account.getAccountNumber();
        dto.customerId = account.getCustomer().getId();
        dto.accountType = account.getType().name();
        dto.balance = account.getBalance();
        dto.customerName = account.getCustomer().getName();
        dto.customerEmail = account.getCustomer().getEmail();

        if (account instanceof CurrentAccount) {
            dto.overdraftLimit =
                    ((CurrentAccount) account).getOverdraftLimit();
        }

        return dto;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getAccountType() {
        return accountType;
    }

    public double getBalance() {
        return balance;
    }

    public double getOverdraftLimit() {
        return overdraftLimit;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }
}

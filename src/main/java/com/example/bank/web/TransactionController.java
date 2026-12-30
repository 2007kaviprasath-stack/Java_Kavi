package com.example.bank.web;

import com.example.bank.BankService;
import com.example.bank.dto.DepositRequest;
import com.example.bank.dto.TransactionResult;
import com.example.bank.dto.TransferRequest;
import com.example.bank.dto.TransferResult;
import com.example.bank.dto.WithdrawRequest;
import com.example.bank.jpa.JpaBankingService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private final BankService bankService;
    private final JpaBankingService jpaBankingService;

    public TransactionController(
            BankService bankService,
            ObjectProvider<JpaBankingService> jpaProvider) {

        this.bankService = bankService;
        this.jpaBankingService = jpaProvider.getIfAvailable();
    }

    // Deposit money
    @PostMapping("/deposit")
    @PreAuthorize("hasAnyRole('ADMIN','TELLER')")
    public TransactionResult deposit(
            @Valid @RequestBody DepositRequest request)
            throws Exception {

        bankService.deposit(
                request.getAccountNumber(),
                request.getAmount()
        );

        double balance = bankService.checkBalance(
                request.getAccountNumber()
        );

        return new TransactionResult(
                "Deposit successful",
                request.getAccountNumber(),
                request.getAmount(),
                balance
        );
    }

    // Withdraw money
    @PostMapping("/withdraw")
    @PreAuthorize("hasAnyRole('ADMIN','TELLER')")
    public TransactionResult withdraw(
            @Valid @RequestBody WithdrawRequest request)
            throws Exception {

        bankService.withdraw(
                request.getAccountNumber(),
                request.getAmount()
        );

        double balance = bankService.checkBalance(
                request.getAccountNumber()
        );

        return new TransactionResult(
                "Withdrawal successful",
                request.getAccountNumber(),
                request.getAmount(),
                balance
        );
    }

    // Transfer money (idempotent via Idempotency-Key header)
    @PostMapping("/transfer")
    @PreAuthorize("isAuthenticated()")
    public TransferResult transfer(
            @RequestHeader(value = "Idempotency-Key", required = false)
            String idempotencyKey,
            @Valid @RequestBody TransferRequest request)
            throws Exception {

        if (jpaBankingService != null) {
            return jpaBankingService.transfer(
                    request.getFromAccount(),
                    request.getToAccount(),
                    request.getAmount(),
                    idempotencyKey
            );
        }

        bankService.transfer(
                request.getFromAccount(),
                request.getToAccount(),
                request.getAmount()
        );

        double fromBalance = bankService.checkBalance(
                request.getFromAccount()
        );

        double toBalance = bankService.checkBalance(
                request.getToAccount()
        );

        return new TransferResult(
                "Transfer successful",
                request.getFromAccount(),
                request.getToAccount(),
                request.getAmount(),
                fromBalance,
                toBalance
        );
    }
}

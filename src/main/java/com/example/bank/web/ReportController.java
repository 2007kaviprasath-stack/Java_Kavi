package com.example.bank.web;

import com.example.bank.Account;
import com.example.bank.AccountType;
import com.example.bank.BankService;
import com.example.bank.Transaction;
import com.example.bank.dto.AccountDto;
import com.example.bank.dto.PageResponse;
import com.example.bank.dto.TransactionDto;
import com.example.bank.jpa.JpaBankingService;
import com.example.bank.jpa.entity.TransactionEntity;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final BankService bankService;
    private final JpaBankingService jpaBankingService;

    public ReportController(
            BankService bankService,
            ObjectProvider<JpaBankingService> jpaProvider) {

        this.bankService = bankService;
        this.jpaBankingService = jpaProvider.getIfAvailable();
    }

    // High-value accounts
    @GetMapping("/high-value")
    @PreAuthorize("hasAnyRole('ADMIN','TELLER')")
    public List<AccountDto> highValueAccounts(
            @RequestParam(defaultValue = "10000") double threshold) {

        return bankService.getHighValueAccounts(threshold)
                .stream()
                .map(AccountDto::from)
                .toList();
    }

    // Total balance grouped by account type
    @GetMapping("/totals-by-type")
    @PreAuthorize("hasAnyRole('ADMIN','TELLER')")
    public Map<AccountType, Double> totalsByType() {
        return bankService.getTotalBalanceByAccountType();
    }

    // Total deposits grouped by account type
    @GetMapping("/deposits-by-type")
    @PreAuthorize("hasAnyRole('ADMIN','TELLER')")
    public Map<AccountType, Double> depositsByType() {
        return bankService.getTotalDepositsByAccountType();
    }

    /**
     * Two modes:
     *   ?n=3 or ?limit=3  -> flat list of top-N (backward compatible)
     *   ?page=0&size=20   -> PageResponse envelope
     */
    @GetMapping("/top-transactions")
    @PreAuthorize("hasAnyRole('ADMIN','TELLER')")
    public Object topTransactions(
            @RequestParam(required = false) Integer n,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer page,
            @RequestParam(defaultValue = "20") int size) {

        if (page != null && jpaBankingService != null) {
            Pageable pageable = PageRequest.of(
                    Math.max(0, page),
                    Math.min(Math.max(1, size), 100)
            );
            Page<TransactionEntity> p =
                    jpaBankingService.getTopTransactionsPage(pageable);
            return PageResponse.from(p, TransactionDto::fromEntity);
        }

        int count = n != null ? n : (limit != null ? limit : 5);
        List<Transaction> transactions = bankService.getTopTransactions(count);

        return IntStream.range(0, transactions.size())
                .mapToObj(i -> TransactionDto.from(
                        transactions.get(i),
                        transactions.get(i).getAccountNumber(),
                        i
                ))
                .toList();
    }

    // Top customers
    @GetMapping("/top-customers")
    @PreAuthorize("hasAnyRole('ADMIN','TELLER')")
    public List<String> topCustomers(
            @RequestParam(defaultValue = "5") int limit) {

        return bankService.getTopCustomersByBalance(limit);
    }

    // Richest account
    @GetMapping("/richest-account")
    @PreAuthorize("hasAnyRole('ADMIN','TELLER')")
    public ResponseEntity<AccountDto> richestAccount() {
        Optional<Account> richest = bankService.getRichestAccount();

        return richest
                .map(AccountDto::from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}

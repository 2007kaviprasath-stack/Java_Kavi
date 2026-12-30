package com.example.bank.web;

import java.util.List;
import java.util.stream.IntStream;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.bank.Account;
import com.example.bank.AccountNotFoundException;
import com.example.bank.BankService;
import com.example.bank.Customer;
import com.example.bank.Transaction;
import com.example.bank.dto.AccountDto;
import com.example.bank.dto.DepositRequest;
import com.example.bank.dto.OpenAccountRequest;
import com.example.bank.dto.PageResponse;
import com.example.bank.dto.PatchAccountRequest;
import com.example.bank.dto.TransactionDto;
import com.example.bank.dto.TransactionResult;
import com.example.bank.dto.TransferRequest;
import com.example.bank.dto.TransferResult;
import com.example.bank.dto.WithdrawRequest;
import com.example.bank.jpa.JpaBankingService;
import com.example.bank.jpa.entity.TransactionEntity;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {

    private final BankService bankService;
    private final JpaBankingService jpaBankingService;

    public AccountController(
            BankService bankService,
            ObjectProvider<JpaBankingService> jpaProvider) {

        this.bankService = bankService;
        this.jpaBankingService = jpaProvider.getIfAvailable();
    }

    // ── LIST — paged + filtered ──
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public PageResponse<AccountDto> getAllAccounts(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String customerId,
            @RequestParam(required = false) Double minBalance,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "accountNumber,asc") String sort) {

        if (jpaBankingService == null) {
            List<AccountDto> all = bankService.getAllAccounts()
                    .stream()
                    .map(AccountDto::from)
                    .toList();
            return new PageResponse<>(
                    all, 0, all.size(), all.size(), 1, true, true
            );
        }

        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(Math.max(1, size), 100),
                parseSort(sort)
        );

        return jpaBankingService.findAccountsPaged(
                type, customerId, minBalance, search, pageable
        );
    }

    // ── GET one ──
    @GetMapping("/{number}")
    @PreAuthorize("isAuthenticated()")
    public AccountDto getAccount(@PathVariable String number)
            throws AccountNotFoundException {

        return AccountDto.from(bankService.getAccount(number));
    }

    // ── STATEMENT — paged ──
    @GetMapping("/{number}/transactions")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<TransactionDto> getTransactions(
            @PathVariable String number,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size)
            throws AccountNotFoundException {

        if (jpaBankingService == null) {
            List<Transaction> transactions = bankService.getStatement(number);
            List<TransactionDto> content = IntStream.range(0, transactions.size())
                    .mapToObj(i -> TransactionDto.from(
                            transactions.get(i), number, i))
                    .toList();
            return new PageResponse<>(
                    content, 0, content.size(), content.size(), 1, true, true
            );
        }

        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(Math.max(1, size), 100)
        );

        Page<TransactionEntity> resultPage =
                jpaBankingService.getStatementPage(number, pageable);

        return PageResponse.from(resultPage, TransactionDto::fromEntity);
    }

    // ── CREATE ──
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','TELLER')")
    public AccountDto openAccount(
            @Valid @RequestBody OpenAccountRequest request) {

        Customer customer = new Customer(
                request.getCustomerId(),
                request.getCustomerName(),
                request.getCustomerEmail()
        );

        Account account;

        if ("SAVINGS".equalsIgnoreCase(request.getAccountType())) {
            account = bankService.openSavingsAccount(
                    customer,
                    request.getInitialDeposit()
            );
        } else if ("CURRENT".equalsIgnoreCase(request.getAccountType())) {
            double overdraft = request.getOverdraftLimit() != null
                    ? request.getOverdraftLimit()
                    : 0.0;
            account = bankService.openCurrentAccount(
                    customer,
                    request.getInitialDeposit(),
                    overdraft
            );
        } else {
            throw new IllegalArgumentException(
                    "Invalid account type: " + request.getAccountType()
            );
        }

        return AccountDto.from(account);
    }

    // ── PATCH ──
    @PatchMapping("/{number}")
    @PreAuthorize("hasAnyRole('ADMIN','TELLER')")
    public AccountDto patchAccount(
            @PathVariable String number,
            @RequestBody PatchAccountRequest request)
            throws AccountNotFoundException {

        if (jpaBankingService == null) {
            throw new IllegalStateException("PATCH requires bank.repository=jpa");
        }

        return AccountDto.from(
                jpaBankingService.patchAccount(
                        number,
                        request != null ? request.overdraftLimit() : null
                )
        );
    }

    // ── DELETE ──
    @DeleteMapping("/{number}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteAccount(@PathVariable String number)
            throws AccountNotFoundException {

        if (jpaBankingService == null) {
            throw new IllegalStateException("DELETE requires bank.repository=jpa");
        }

        jpaBankingService.deleteAccount(number);
        return ResponseEntity.noContent().build();
    }

    // ── APPLY INTEREST ──
    @PostMapping("/{number}/interest")
    @PreAuthorize("hasAnyRole('ADMIN','TELLER')")
    public AccountDto applyInterest(@PathVariable String number)
            throws AccountNotFoundException {

        bankService.applyInterest(number);

        return AccountDto.from(
                bankService.getAccount(number)
        );
    }

    // ── Legacy deposit/withdraw/transfer routes preserved ──
    @PostMapping("/{number}/deposit")
    public TransactionResult deposit(
            @PathVariable String number,
            @Valid @RequestBody DepositRequest request)
            throws Exception {

        bankService.deposit(number, request.getAmount());
        double balance = bankService.checkBalance(number);

        return new TransactionResult(
                "Deposit successful",
                number,
                request.getAmount(),
                balance
        );
    }

    @PostMapping("/{number}/withdraw")
    public TransactionResult withdraw(
            @PathVariable String number,
            @Valid @RequestBody WithdrawRequest request)
            throws Exception {

        bankService.withdraw(number, request.getAmount());
        double balance = bankService.checkBalance(number);

        return new TransactionResult(
                "Withdrawal successful",
                number,
                request.getAmount(),
                balance
        );
    }

    @PostMapping("/transfer")
    public TransferResult transfer(
            @Valid @RequestBody TransferRequest request)
            throws Exception {

        bankService.transfer(
                request.getFromAccount(),
                request.getToAccount(),
                request.getAmount()
        );

        double fromBalance = bankService.checkBalance(request.getFromAccount());
        double toBalance = bankService.checkBalance(request.getToAccount());

        return new TransferResult(
                "Transfer successful",
                request.getFromAccount(),
                request.getToAccount(),
                request.getAmount(),
                fromBalance,
                toBalance
        );
    }

    private static Sort parseSort(String sortParam) {
        if (sortParam == null || sortParam.isBlank()) {
            return Sort.by(Sort.Direction.ASC, "accountNumber");
        }

        String[] parts = sortParam.split(",");
        String property = parts[0].trim();
        if (parts.length == 2) {
            return Sort.by(
                    Sort.Direction.fromString(parts[1].trim()),
                    property
            );
        }

        return Sort.by(Sort.Direction.ASC, property);
    }
}

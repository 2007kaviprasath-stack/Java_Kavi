package com.example.bank.jpa;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.bank.Account;
import com.example.bank.AccountNotFoundException;
import com.example.bank.InsufficientFundsException;
import com.example.bank.SavingsAccount;
import com.example.bank.Transaction;
import com.example.bank.TransactionType;
import com.example.bank.dto.AccountDto;
import com.example.bank.dto.PageResponse;
import com.example.bank.dto.TransferResult;
import com.example.bank.jpa.entity.AccountEntity;
import com.example.bank.jpa.entity.CurrentAccountEntity;
import com.example.bank.jpa.entity.TransactionEntity;
import com.example.bank.jpa.repository.AccountJpaRepository;
import com.example.bank.jpa.repository.TransactionJpaRepository;
import com.example.bank.jpa.spec.AccountSpecs;
import com.example.bank.service.IdempotencyService;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class JpaBankingService {

    private static final String TRANSFER_ENDPOINT = "POST /api/transactions/transfer";

    private final AccountJpaRepository accountRepository;
    private final TransactionJpaRepository transactionRepository;
    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    public JpaBankingService(
            AccountJpaRepository accountRepository,
            TransactionJpaRepository transactionRepository,
            IdempotencyService idempotencyService,
            ObjectMapper objectMapper) {

        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.idempotencyService = idempotencyService;
        this.objectMapper = objectMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public void deposit(String accountNumber, double amount)
            throws AccountNotFoundException {

        AccountEntity entity = findLockedAccount(accountNumber);

        Account account = BankMapper.toAccount(entity);
        int previousCount = account.getTransactions().size();

        account.deposit(amount);

        BankMapper.updateAccountEntity(account, entity);

        saveNewTransactions(account, entity, previousCount);
    }

    @Transactional(rollbackFor = Exception.class)
    public void withdraw(String accountNumber, double amount)
            throws AccountNotFoundException, InsufficientFundsException {

        AccountEntity entity = findLockedAccount(accountNumber);

        Account account = BankMapper.toAccount(entity);
        int previousCount = account.getTransactions().size();

        account.withdraw(amount);

        BankMapper.updateAccountEntity(account, entity);

        saveNewTransactions(account, entity, previousCount);
    }

    @Transactional(rollbackFor = Exception.class)
    public void transfer(
            String fromNumber,
            String toNumber,
            double amount)
            throws AccountNotFoundException, InsufficientFundsException {

        transfer(fromNumber, toNumber, amount, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public TransferResult transfer(
            String fromNumber,
            String toNumber,
            double amount,
            String idemKey)
            throws AccountNotFoundException, InsufficientFundsException {

        String reqHash = IdempotencyService.sha256(
                fromNumber + "|" + toNumber + "|" + amount
        );

        String trimmedKey = idemKey != null ? idemKey.trim() : null;
        if (trimmedKey != null && !trimmedKey.isEmpty()) {
            if (trimmedKey.length() > 64) {
                throw new IllegalArgumentException(
                        "Idempotency-Key must be at most 64 characters"
                );
            }

            Optional<String> cached = idempotencyService.find(
                    trimmedKey, TRANSFER_ENDPOINT, reqHash
            );
            if (cached.isPresent()) {
                try {
                    return objectMapper.readValue(
                            cached.get(), TransferResult.class
                    );
                } catch (Exception e) {
                    throw new IllegalStateException(
                            "Corrupt idempotency record", e
                    );
                }
            }
        }

        if (fromNumber.equals(toNumber)) {
            throw new IllegalArgumentException(
                    "Cannot transfer to the same account"
            );
        }

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Transfer amount must be positive"
            );
        }

        // Lock accounts in consistent order to reduce deadlocks.
        String firstNumber =
                fromNumber.compareTo(toNumber) < 0
                        ? fromNumber : toNumber;

        String secondNumber =
                fromNumber.compareTo(toNumber) < 0
                        ? toNumber : fromNumber;

        AccountEntity firstEntity = findLockedAccount(firstNumber);
        AccountEntity secondEntity = findLockedAccount(secondNumber);

        AccountEntity fromEntity =
                fromNumber.equals(firstNumber)
                        ? firstEntity : secondEntity;

        AccountEntity toEntity =
                toNumber.equals(firstNumber)
                        ? firstEntity : secondEntity;

        Account from = BankMapper.toAccount(fromEntity);
        Account to = BankMapper.toAccount(toEntity);

        // Apply both operations inside one database transaction.
        from.withdraw(amount);
        to.deposit(amount);

        BankMapper.updateAccountEntity(from, fromEntity);
        BankMapper.updateAccountEntity(to, toEntity);

        // Record explicit transfer entries only (avoid duplicating WITHDRAW/DEPOSIT rows).
        addTransferTransaction(
                fromEntity,
                TransactionType.TRANSFER_OUT,
                amount,
                from.getBalance(),
                "Transfer to " + toNumber
        );

        addTransferTransaction(
                toEntity,
                TransactionType.TRANSFER_IN,
                amount,
                to.getBalance(),
                "Transfer from " + fromNumber
        );

        TransferResult result = new TransferResult(
                "Transfer successful",
                fromNumber,
                toNumber,
                amount,
                from.getBalance(),
                to.getBalance()
        );

        if (trimmedKey != null && !trimmedKey.isEmpty()) {
            try {
                idempotencyService.store(
                        trimmedKey,
                        TRANSFER_ENDPOINT,
                        reqHash,
                        objectMapper.writeValueAsString(result)
                );
            } catch (Exception e) {
                throw new IllegalStateException(
                        "Cannot persist idempotency record", e
                );
            }
        }

        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public void applyInterest(String accountNumber)
            throws AccountNotFoundException {

        AccountEntity entity = findLockedAccount(accountNumber);
        Account account = BankMapper.toAccount(entity);

        if (!(account instanceof SavingsAccount savings)) {
            throw new IllegalArgumentException(
                    "Interest applies only to savings accounts"
            );
        }

        int previousCount = savings.getTransactions().size();
        savings.applyInterest();

        BankMapper.updateAccountEntity(savings, entity);
        saveNewTransactions(savings, entity, previousCount);
    }

    // ── Phase 10: PATCH ──
    @Transactional(rollbackFor = Exception.class)
    public Account patchAccount(String accountNumber, Double newOverdraftLimit)
            throws AccountNotFoundException {

        AccountEntity entity = accountRepository
                .findWithDetailsByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(accountNumber));

        if (newOverdraftLimit != null) {
            if (newOverdraftLimit < 0) {
                throw new IllegalArgumentException(
                        "overdraftLimit cannot be negative"
                );
            }
            if (!(entity instanceof CurrentAccountEntity currentEntity)) {
                throw new IllegalArgumentException(
                        "overdraftLimit can only be patched on CURRENT accounts"
                );
            }
            currentEntity.setOverdraftLimit(newOverdraftLimit);
            accountRepository.save(entity);
        }

        return BankMapper.toAccount(entity);
    }

    // ── Phase 10: DELETE ──
    @Transactional(rollbackFor = Exception.class)
    public void deleteAccount(String accountNumber)
            throws AccountNotFoundException {

        AccountEntity entity = accountRepository
                .findWithDetailsByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(accountNumber));

        if (Math.abs(entity.getBalance()) > 0.001) {
            throw new IllegalArgumentException(
                    "Cannot delete account " + accountNumber
                            + " — non-zero balance (" + entity.getBalance()
                            + "). Withdraw all funds first."
            );
        }

        accountRepository.delete(entity);
    }

    // ── Phase 10: paged reads ──
    @Transactional(readOnly = true)
    public PageResponse<AccountDto> findAccountsPaged(
            String type,
            String customerId,
            Double minBalance,
            String search,
            Pageable pageable) {

        Specification<AccountEntity> spec = Specification
                .where(AccountSpecs.hasType(type))
                .and(AccountSpecs.hasCustomer(customerId))
                .and(AccountSpecs.minBalance(minBalance))
                .and(AccountSpecs.searchNumber(search));

        Page<AccountEntity> page = accountRepository.findAll(spec, pageable);
        return PageResponse.from(page, e -> AccountDto.from(BankMapper.toAccount(e)));
    }

    @Transactional(readOnly = true)
    public Page<TransactionEntity> getStatementPage(
            String accountNumber,
            Pageable pageable)
            throws AccountNotFoundException {

        if (!accountRepository.existsById(accountNumber)) {
            throw new AccountNotFoundException(accountNumber);
        }

        return transactionRepository.findByAccountNumberPaged(
                accountNumber, pageable
        );
    }

    @Transactional(readOnly = true)
    public Page<TransactionEntity> getTopTransactionsPage(Pageable pageable) {
        return transactionRepository.findTopByAmountPaged(pageable);
    }

    private AccountEntity findLockedAccount(String accountNumber)
            throws AccountNotFoundException {

        return accountRepository
                .findWithLockByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(accountNumber));
    }

    private void saveNewTransactions(
            Account account,
            AccountEntity entity,
            int previousCount) {

        List<Transaction> transactions = account.getTransactions();

        for (int i = previousCount; i < transactions.size(); i++) {

            Transaction transaction = transactions.get(i);

            TransactionEntity transactionEntity =
                    new TransactionEntity();

            transactionEntity.setAccount(entity);
            transactionEntity.setType(transaction.getType());
            transactionEntity.setAmount(transaction.getAmount());
            transactionEntity.setBalanceAfter(
                    transaction.getBalanceAfter()
            );
            transactionEntity.setDescription(
                    transaction.getDescription()
            );
            transactionEntity.setCreatedAt(
                    transaction.getTimestamp()
            );

            entity.getTransactions().add(transactionEntity);
        }
    }

    private void addTransferTransaction(
            AccountEntity account,
            TransactionType type,
            double amount,
            double balanceAfter,
            String description) {

        TransactionEntity transaction = new TransactionEntity();

        transaction.setAccount(account);
        transaction.setType(type);
        transaction.setAmount(amount);
        transaction.setBalanceAfter(balanceAfter);
        transaction.setDescription(description);

        account.getTransactions().add(transaction);
    }
}

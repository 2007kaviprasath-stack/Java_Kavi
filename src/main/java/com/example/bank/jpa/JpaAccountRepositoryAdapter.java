
package com.example.bank.jpa;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.transaction.annotation.Transactional;

import com.example.bank.Account;
import com.example.bank.AccountNotFoundException;
import com.example.bank.AccountRepository;
import com.example.bank.Customer;
import com.example.bank.jpa.entity.AccountEntity;
import com.example.bank.jpa.entity.UserEntity;
import com.example.bank.jpa.repository.AccountJpaRepository;
import com.example.bank.jpa.repository.UserJpaRepository;

@Transactional
public class JpaAccountRepositoryAdapter implements AccountRepository {

    private final AccountJpaRepository accountJpaRepository;
    private final UserJpaRepository userJpaRepository;

    public JpaAccountRepositoryAdapter(
            AccountJpaRepository accountJpaRepository,
            UserJpaRepository userJpaRepository) {

        this.accountJpaRepository = accountJpaRepository;
        this.userJpaRepository = userJpaRepository;
    }

    @Override
    public void save(Account account) {

        if (account == null || account.getCustomer() == null) {
            throw new IllegalArgumentException(
                    "Account and customer cannot be null"
            );
        }

        Customer customer = account.getCustomer();

        UserEntity userEntity = userJpaRepository
                .findById(customer.getId())
                .orElseGet(() -> userJpaRepository.save(
                        BankMapper.toUserEntity(customer)
                ));

        AccountEntity accountEntity =
                BankMapper.toAccountEntity(account);

        accountEntity.setCustomer(userEntity);

        accountJpaRepository.save(accountEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public Account findByNumber(String accountNumber)
            throws AccountNotFoundException {

        AccountEntity entity = accountJpaRepository
                .findWithDetailsByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(accountNumber));

        return BankMapper.toAccount(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> findAll() {

        return accountJpaRepository.findAllWithDetails()
                .stream()
                .map(BankMapper::toAccount)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> findByCustomer(String customerId) {

        return accountJpaRepository
                .findByCustomerIdWithDetails(customerId)
                .stream()
                .map(BankMapper::toAccount)
                .collect(Collectors.toList());
    }

    @Override
    public void delete(String accountNumber) {

        if (!accountJpaRepository.existsById(accountNumber)) {
            throw new IllegalArgumentException(
                    "Account not found: " + accountNumber
            );
        }

        accountJpaRepository.deleteById(accountNumber);
    }
}


package com.transfer.persistence.account;

import com.transfer.account.entity.Account;
import com.transfer.account.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class AccountRepositoryAdapter implements AccountRepository {

    private final JpaAccountRepository jpa;

    @Override
    public Account save(Account account) {
        return jpa.save(account);
    }

    @Override
    public Optional<Account> findByAccountNumber(String accountNumber) {
        return jpa.findByAccountNumber(accountNumber);
    }

    @Override
    public Optional<Account> findByIdWithLock(Long id) {
        return jpa.findByIdWithLock(id);
    }

    @Override
    public boolean existsByAccountNumber(String accountNumber) {
        return jpa.existsByAccountNumber(accountNumber);
    }
}

package com.transfer.account.repository;

import com.transfer.account.entity.Account;

import java.util.Optional;

public interface AccountRepository {
    Account save(Account account);
    Optional<Account> findByAccountNumber(String accountNumber);
    Optional<Account> findByIdWithLock(Long id);
    boolean existsByAccountNumber(String accountNumber);
}

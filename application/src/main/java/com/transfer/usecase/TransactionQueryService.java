package com.transfer.usecase;

import com.transfer.account.entity.Account;
import com.transfer.account.repository.AccountRepository;
import com.transfer.common.exception.AccountNotFoundException;
import com.transfer.port.in.TransactionQueryUseCase;
import com.transfer.transaction.entity.Transaction;
import com.transfer.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TransactionQueryService implements TransactionQueryUseCase {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<Transaction> getTransactions(String accountNumber, Pageable pageable) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("계좌를 찾을 수 없습니다: " + accountNumber));
        return transactionRepository.findByAccountIdOrderByCreatedAtDesc(account.getId(), pageable);
    }
}

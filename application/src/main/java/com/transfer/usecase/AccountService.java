package com.transfer.usecase;

import com.transfer.account.entity.Account;
import com.transfer.account.repository.AccountRepository;
import com.transfer.common.exception.AccountNotFoundException;
import com.transfer.port.in.AccountUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountService implements AccountUseCase {

    private final AccountRepository accountRepository;

    @Override
    @Transactional
    public Account createAccount(CreateAccountCommand command) {
        if (command.accountNumber() != null &&
                accountRepository.existsByAccountNumber(command.accountNumber())) {
            throw new IllegalArgumentException("이미 존재하는 계좌번호입니다: " + command.accountNumber());
        }

        String accountNumber = command.accountNumber() != null
                ? command.accountNumber()
                : generateAccountNumber();

        Account account = Account.builder()
                .ownerName(command.ownerName())
                .accountNumber(accountNumber)
                .initialBalance(command.initialBalance())
                .build();

        return accountRepository.save(account);
    }

    @Override
    @Transactional
    public void deleteAccount(String accountNumber) {
        Account account = findActiveAccount(accountNumber);
        account.delete();
        accountRepository.save(account);
    }

    @Override
    @Transactional(readOnly = true)
    public Account getAccount(String accountNumber) {
        return findActiveAccount(accountNumber);
    }

    private Account findActiveAccount(String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("계좌를 찾을 수 없습니다: " + accountNumber));
        if (account.isDeleted()) {
            throw new AccountNotFoundException("삭제된 계좌입니다: " + accountNumber);
        }
        return account;
    }

    private String generateAccountNumber() {
        // 실제 환경에서는 더 정교한 계좌번호 생성 로직 필요
        return "ACC" + System.currentTimeMillis();
    }
}

package com.transfer.usecase;

import com.transfer.account.entity.Account;
import com.transfer.account.repository.AccountRepository;
import com.transfer.common.exception.AccountNotFoundException;
import com.transfer.common.exception.DailyLimitExceededException;
import com.transfer.port.in.TransferUseCase;
import com.transfer.transaction.entity.Transaction;
import com.transfer.transaction.entity.TransactionType;
import com.transfer.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransferService implements TransferUseCase {

    private static final BigDecimal DAILY_WITHDRAWAL_LIMIT = new BigDecimal("1000000");
    private static final BigDecimal DAILY_TRANSFER_LIMIT = new BigDecimal("3000000");
    private static final BigDecimal TRANSFER_FEE_RATE = new BigDecimal("0.01");

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    @Override
    @Transactional
    public Transaction deposit(DepositCommand command) {
        Account account = findActiveAccount(command.accountNumber());
        account.deposit(command.amount());
        accountRepository.save(account);

        return transactionRepository.save(Transaction.builder()
                .accountId(account.getId())
                .type(TransactionType.DEPOSIT)
                .amount(command.amount())
                .balanceAfter(account.getBalance())
                .description(command.description())
                .build());
    }

    @Override
    @Transactional
    public Transaction withdraw(WithdrawCommand command) {
        Account account = findActiveAccountWithLock(command.accountNumber());
        checkDailyWithdrawalLimit(account.getId(), command.amount());
        account.withdraw(command.amount());
        accountRepository.save(account);

        return transactionRepository.save(Transaction.builder()
                .accountId(account.getId())
                .type(TransactionType.WITHDRAWAL)
                .amount(command.amount())
                .balanceAfter(account.getBalance())
                .description(command.description())
                .build());
    }

    @Override
    @Transactional
    public TransferResult transfer(TransferCommand command) {
        if (command.fromAccountNumber().equals(command.toAccountNumber())) {
            throw new IllegalArgumentException("출금 계좌와 입금 계좌가 동일합니다.");
        }

        // 동시성 이슈 방지를 위해 계좌번호 사전순으로 락 획득
        Account fromAccount;
        Account toAccount;
        if (command.fromAccountNumber().compareTo(command.toAccountNumber()) < 0) {
            fromAccount = findActiveAccountWithLock(command.fromAccountNumber());
            toAccount = findActiveAccountWithLock(command.toAccountNumber());
        } else {
            toAccount = findActiveAccountWithLock(command.toAccountNumber());
            fromAccount = findActiveAccountWithLock(command.fromAccountNumber());
        }

        checkDailyTransferLimit(fromAccount.getId(), command.amount());

        BigDecimal fee = command.amount().multiply(TRANSFER_FEE_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalDeduction = command.amount().add(fee);

        fromAccount.withdraw(totalDeduction);
        toAccount.deposit(command.amount());

        accountRepository.save(fromAccount);
        accountRepository.save(toAccount);

        Transaction senderTx = transactionRepository.save(Transaction.builder()
                .accountId(fromAccount.getId())
                .type(TransactionType.TRANSFER_OUT)
                .amount(command.amount())
                .fee(fee)
                .balanceAfter(fromAccount.getBalance())
                .counterpartAccountId(toAccount.getId())
                .description(command.description())
                .build());

        Transaction receiverTx = transactionRepository.save(Transaction.builder()
                .accountId(toAccount.getId())
                .type(TransactionType.TRANSFER_IN)
                .amount(command.amount())
                .balanceAfter(toAccount.getBalance())
                .counterpartAccountId(fromAccount.getId())
                .description(command.description())
                .build());

        return new TransferResult(senderTx, receiverTx, fee);
    }

    private void checkDailyWithdrawalLimit(Long accountId, BigDecimal amount) {
        BigDecimal todayTotal = getDailyTotal(accountId, List.of(TransactionType.WITHDRAWAL));
        if (todayTotal.add(amount).compareTo(DAILY_WITHDRAWAL_LIMIT) > 0) {
            BigDecimal remaining = DAILY_WITHDRAWAL_LIMIT.subtract(todayTotal);
            throw new DailyLimitExceededException(
                    String.format("일일 출금 한도를 초과합니다. 오늘 출금 가능 잔여 한도: %s원", remaining));
        }
    }

    private void checkDailyTransferLimit(Long accountId, BigDecimal amount) {
        BigDecimal todayTotal = getDailyTotal(accountId, List.of(TransactionType.TRANSFER_OUT));
        if (todayTotal.add(amount).compareTo(DAILY_TRANSFER_LIMIT) > 0) {
            BigDecimal remaining = DAILY_TRANSFER_LIMIT.subtract(todayTotal);
            throw new DailyLimitExceededException(
                    String.format("일일 이체 한도를 초과합니다. 오늘 이체 가능 잔여 한도: %s원", remaining));
        }
    }

    private BigDecimal getDailyTotal(Long accountId, List<TransactionType> types) {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = LocalDate.now().atTime(LocalTime.MAX);
        BigDecimal total = transactionRepository.sumAmountByAccountIdAndTypeInAndCreatedAtBetween(
                accountId, types, startOfDay, endOfDay);
        return total != null ? total : BigDecimal.ZERO;
    }

    private Account findActiveAccount(String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("계좌를 찾을 수 없습니다: " + accountNumber));
        if (account.isDeleted()) {
            throw new AccountNotFoundException("삭제된 계좌입니다: " + accountNumber);
        }
        return account;
    }

    private Account findActiveAccountWithLock(String accountNumber) {
        // findByAccountNumber로 id를 먼저 조회 후 락으로 재조회
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("계좌를 찾을 수 없습니다: " + accountNumber));
        if (account.isDeleted()) {
            throw new AccountNotFoundException("삭제된 계좌입니다: " + accountNumber);
        }
        return accountRepository.findByIdWithLock(account.getId())
                .orElseThrow(() -> new AccountNotFoundException("계좌를 찾을 수 없습니다: " + accountNumber));
    }
}

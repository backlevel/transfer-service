package com.transfer.usecase;

import com.transfer.account.entity.Account;
import com.transfer.account.repository.AccountRepository;
import com.transfer.common.exception.DailyLimitExceededException;
import com.transfer.common.exception.InsufficientBalanceException;
import com.transfer.port.in.TransferUseCase;
import com.transfer.transaction.entity.Transaction;
import com.transfer.transaction.entity.TransactionType;
import com.transfer.transaction.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private TransferService transferService;

    private Account fromAccount;
    private Account toAccount;

    @BeforeEach
    void setUp() {
        fromAccount = Account.builder()
                .accountNumber("FROM-001")
                .ownerName("송금자")
                .initialBalance(new BigDecimal("5000000"))
                .build();
        toAccount = Account.builder()
                .accountNumber("TO-002")
                .ownerName("수취자")
                .initialBalance(new BigDecimal("1000000"))
                .build();

        // fromAccount.id = 1, toAccount.id = 2 를 리플렉션 없이 save mock으로 처리
    }

    // --- 입금 테스트 ---

    @Test
    @DisplayName("입금 성공")
    void deposit_success() {
        given(accountRepository.findByAccountNumber("FROM-001")).willReturn(Optional.of(fromAccount));
        given(accountRepository.save(any())).willReturn(fromAccount);
        given(transactionRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

        Transaction tx = transferService.deposit(
                new TransferUseCase.DepositCommand("FROM-001", new BigDecimal("100000"), "테스트 입금"));

        assertThat(fromAccount.getBalance()).isEqualByComparingTo("5100000");
        then(transactionRepository).should().save(any(Transaction.class));
    }

    @Test
    @DisplayName("입금 실패 - 유효하지 않은 금액(0)")
    void deposit_zeroAmount_throws() {
        given(accountRepository.findByAccountNumber("FROM-001")).willReturn(Optional.of(fromAccount));

        assertThatThrownBy(() ->
                transferService.deposit(
                        new TransferUseCase.DepositCommand("FROM-001", BigDecimal.ZERO, null))
        ).isInstanceOf(IllegalArgumentException.class);
    }

    // --- 출금 테스트 ---

    @Test
    @DisplayName("출금 성공")
    void withdraw_success() {
        given(accountRepository.findByAccountNumber("FROM-001")).willReturn(Optional.of(fromAccount));
        given(accountRepository.findByIdWithLock(any())).willReturn(Optional.of(fromAccount));
        given(transactionRepository.sumAmountByAccountIdAndTypeInAndCreatedAtBetween(
                any(), any(), any(), any())).willReturn(BigDecimal.ZERO);
        given(accountRepository.save(any())).willReturn(fromAccount);
        given(transactionRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

        Transaction tx = transferService.withdraw(
                new TransferUseCase.WithdrawCommand("FROM-001", new BigDecimal("300000"), "출금 테스트"));

        assertThat(fromAccount.getBalance()).isEqualByComparingTo("4700000");
    }

    @Test
    @DisplayName("출금 실패 - 잔액 부족")
    void withdraw_insufficientBalance_throws() {
        Account poorAccount = Account.builder()
                .accountNumber("POOR-001")
                .ownerName("빈털터리")
                .initialBalance(new BigDecimal("1000"))
                .build();

        given(accountRepository.findByAccountNumber("POOR-001")).willReturn(Optional.of(poorAccount));
        given(accountRepository.findByIdWithLock(any())).willReturn(Optional.of(poorAccount));
        given(transactionRepository.sumAmountByAccountIdAndTypeInAndCreatedAtBetween(
                any(), any(), any(), any())).willReturn(BigDecimal.ZERO);

        assertThatThrownBy(() ->
                transferService.withdraw(
                        new TransferUseCase.WithdrawCommand("POOR-001", new BigDecimal("50000"), null))
        ).isInstanceOf(InsufficientBalanceException.class);
    }

    @Test
    @DisplayName("출금 실패 - 일 한도 초과 (1,000,000원)")
    void withdraw_dailyLimitExceeded_throws() {
        given(accountRepository.findByAccountNumber("FROM-001")).willReturn(Optional.of(fromAccount));
        given(accountRepository.findByIdWithLock(any())).willReturn(Optional.of(fromAccount));
        // 오늘 이미 800,000원 출금
        given(transactionRepository.sumAmountByAccountIdAndTypeInAndCreatedAtBetween(
                any(), any(), any(), any())).willReturn(new BigDecimal("800000"));

        assertThatThrownBy(() ->
                transferService.withdraw(
                        new TransferUseCase.WithdrawCommand("FROM-001", new BigDecimal("300000"), null))
        ).isInstanceOf(DailyLimitExceededException.class)
                .hasMessageContaining("일일 출금 한도");
    }

    // --- 이체 테스트 ---

    @Test
    @DisplayName("이체 성공 - 수수료 1% 부과 확인")
    void transfer_success_withFee() {
        // 계좌번호 사전순: FROM-001 < TO-002
        given(accountRepository.findByAccountNumber("FROM-001")).willReturn(Optional.of(fromAccount));
        given(accountRepository.findByAccountNumber("TO-002")).willReturn(Optional.of(toAccount));
        given(accountRepository.findByIdWithLock(fromAccount.getId())).willReturn(Optional.of(fromAccount));
        given(accountRepository.findByIdWithLock(toAccount.getId())).willReturn(Optional.of(toAccount));
        given(transactionRepository.sumAmountByAccountIdAndTypeInAndCreatedAtBetween(
                any(), any(), any(), any())).willReturn(BigDecimal.ZERO);
        given(accountRepository.save(any())).willAnswer(inv -> inv.getArgument(0));
        given(transactionRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

        TransferUseCase.TransferResult result = transferService.transfer(
                new TransferUseCase.TransferCommand("FROM-001", "TO-002", new BigDecimal("100000"), "이체 테스트"));

        // 수수료 1% = 1,000원, 출금 총액 = 101,000원
        assertThat(result.fee()).isEqualByComparingTo("1000.00");
        assertThat(fromAccount.getBalance()).isEqualByComparingTo("4899000.00");
        assertThat(toAccount.getBalance()).isEqualByComparingTo("1100000");
    }

    @Test
    @DisplayName("이체 실패 - 동일 계좌 이체")
    void transfer_sameAccount_throws() {
        assertThatThrownBy(() ->
                transferService.transfer(
                        new TransferUseCase.TransferCommand("FROM-001", "FROM-001", new BigDecimal("10000"), null))
        ).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("동일합니다");
    }

    @Test
    @DisplayName("이체 실패 - 일 한도 초과 (3,000,000원)")
    void transfer_dailyLimitExceeded_throws() {
        given(accountRepository.findByAccountNumber("FROM-001")).willReturn(Optional.of(fromAccount));
        given(accountRepository.findByAccountNumber("TO-002")).willReturn(Optional.of(toAccount));
        given(accountRepository.findByIdWithLock(fromAccount.getId())).willReturn(Optional.of(fromAccount));
        given(accountRepository.findByIdWithLock(toAccount.getId())).willReturn(Optional.of(toAccount));
        // 오늘 이미 2,500,000원 이체
        given(transactionRepository.sumAmountByAccountIdAndTypeInAndCreatedAtBetween(
                any(), any(), any(), any())).willReturn(new BigDecimal("2500000"));

        assertThatThrownBy(() ->
                transferService.transfer(
                        new TransferUseCase.TransferCommand("FROM-001", "TO-002", new BigDecimal("600000"), null))
        ).isInstanceOf(DailyLimitExceededException.class)
                .hasMessageContaining("일일 이체 한도");
    }
}

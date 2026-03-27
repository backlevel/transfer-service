package com.transfer.integration;

import com.transfer.account.entity.Account;
import com.transfer.account.repository.AccountRepository;
import com.transfer.port.in.TransferUseCase;
import com.transfer.usecase.TransferService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ConcurrencyTest {

    @Autowired
    private TransferService transferService;

    @Autowired
    private AccountRepository accountRepository;

    @Test
    @DisplayName("동시성: 동시 출금 10건 - 잔액 음수 방지 (비관적 락)")
    void concurrentWithdraw_pessimisticLock_preventsOversell() throws InterruptedException {
        // 계좌 준비: 잔액 500,000원
        Account account = accountRepository.save(Account.builder()
                .accountNumber("CONC-W001")
                .ownerName("동시성테스터")
                .initialBalance(new BigDecimal("500000"))
                .build());

        int threadCount = 10;
        BigDecimal withdrawAmount = new BigDecimal("100000"); // 각 100,000원 → 총 1,000,000원 시도

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    transferService.withdraw(
                            new TransferUseCase.WithdrawCommand("CONC-W001", withdrawAmount, "동시 출금"));
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        Account result = accountRepository.findByAccountNumber("CONC-W001").orElseThrow();

        // 잔액은 절대 음수가 되어서는 안 됨
        assertThat(result.getBalance()).isGreaterThanOrEqualTo(BigDecimal.ZERO);
        // 성공 5건 (500,000 / 100,000) + 실패 5건
        assertThat(successCount.get()).isEqualTo(5);
        assertThat(result.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("동시성: A→B, B→A 교차 이체 - 데드락 방지")
    void concurrentTransfer_noDeadlock() throws InterruptedException {
        Account accA = accountRepository.save(Account.builder()
                .accountNumber("CONC-A001")
                .ownerName("A")
                .initialBalance(new BigDecimal("1000000"))
                .build());
        Account accB = accountRepository.save(Account.builder()
                .accountNumber("CONC-B001")
                .ownerName("B")
                .initialBalance(new BigDecimal("1000000"))
                .build());

        int threadCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger errorCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            boolean aToB = i % 2 == 0;
            executor.submit(() -> {
                try {
                    if (aToB) {
                        transferService.transfer(new TransferUseCase.TransferCommand(
                                "CONC-A001", "CONC-B001", new BigDecimal("10000"), "교차이체"));
                    } else {
                        transferService.transfer(new TransferUseCase.TransferCommand(
                                "CONC-B001", "CONC-A001", new BigDecimal("10000"), "교차이체"));
                    }
                } catch (Exception e) {
                    // 잔액 부족 예외는 정상, 데드락/기타 예외는 카운트
                    if (!(e.getMessage() != null && e.getMessage().contains("잔액"))) {
                        errorCount.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        // 데드락 없이 완료
        assertThat(errorCount.get()).isZero();

        // 두 계좌 합산 잔액 보존 (수수료 차감 가능)
        Account resultA = accountRepository.findByAccountNumber("CONC-A001").orElseThrow();
        Account resultB = accountRepository.findByAccountNumber("CONC-B001").orElseThrow();
        assertThat(resultA.getBalance().add(resultB.getBalance()))
                .isLessThanOrEqualTo(new BigDecimal("2000000")); // 수수료 차감
    }
}

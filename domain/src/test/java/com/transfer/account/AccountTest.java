package com.transfer.account;

import com.transfer.account.entity.Account;
import com.transfer.common.exception.InsufficientBalanceException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

class AccountTest {

    @Test
    @DisplayName("계좌 생성 - 초기 잔액 설정")
    void create_withInitialBalance() {
        Account account = Account.builder()
                .accountNumber("1234")
                .ownerName("테스터")
                .initialBalance(new BigDecimal("50000"))
                .build();

        assertThat(account.getBalance()).isEqualByComparingTo("50000");
        assertThat(account.isDeleted()).isFalse();
    }

    @Test
    @DisplayName("계좌 생성 - 초기 잔액 미설정 시 0")
    void create_withoutInitialBalance_defaultsZero() {
        Account account = Account.builder()
                .accountNumber("1234")
                .ownerName("테스터")
                .build();

        assertThat(account.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("입금 성공")
    void deposit_success() {
        Account account = buildAccount("100000");
        account.deposit(new BigDecimal("50000"));
        assertThat(account.getBalance()).isEqualByComparingTo("150000");
    }

    @Test
    @DisplayName("입금 실패 - 0원 입금")
    void deposit_zeroAmount_throws() {
        Account account = buildAccount("100000");
        assertThatThrownBy(() -> account.deposit(BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("출금 성공")
    void withdraw_success() {
        Account account = buildAccount("100000");
        account.withdraw(new BigDecimal("30000"));
        assertThat(account.getBalance()).isEqualByComparingTo("70000");
    }

    @Test
    @DisplayName("출금 실패 - 잔액 부족")
    void withdraw_insufficientBalance_throws() {
        Account account = buildAccount("10000");
        assertThatThrownBy(() -> account.withdraw(new BigDecimal("20000")))
                .isInstanceOf(InsufficientBalanceException.class)
                .hasMessageContaining("잔액이 부족합니다");
    }

    @Test
    @DisplayName("계좌 삭제")
    void delete_success() {
        Account account = buildAccount("0");
        account.delete();
        assertThat(account.isDeleted()).isTrue();
    }

    @Test
    @DisplayName("이미 삭제된 계좌 재삭제 불가")
    void delete_alreadyDeleted_throws() {
        Account account = buildAccount("0");
        account.delete();
        assertThatThrownBy(account::delete)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("이미 삭제된 계좌");
    }

    private Account buildAccount(String balance) {
        return Account.builder()
                .accountNumber("TEST-001")
                .ownerName("테스터")
                .initialBalance(new BigDecimal(balance))
                .build();
    }
}

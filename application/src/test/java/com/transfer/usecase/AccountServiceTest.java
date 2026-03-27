package com.transfer.usecase;

import com.transfer.account.entity.Account;
import com.transfer.account.repository.AccountRepository;
import com.transfer.common.exception.AccountNotFoundException;
import com.transfer.port.in.AccountUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private AccountService accountService;

    private Account testAccount;

    @BeforeEach
    void setUp() {
        testAccount = Account.builder()
                .accountNumber("1234567890")
                .ownerName("홍길동")
                .initialBalance(new BigDecimal("100000"))
                .build();
    }

    @Test
    @DisplayName("계좌 등록 성공 - 계좌번호 직접 지정")
    void createAccount_withAccountNumber_success() {
        given(accountRepository.existsByAccountNumber("1234567890")).willReturn(false);
        given(accountRepository.save(any(Account.class))).willReturn(testAccount);

        Account result = accountService.createAccount(
                new AccountUseCase.CreateAccountCommand("홍길동", "1234567890", new BigDecimal("100000")));

        assertThat(result.getOwnerName()).isEqualTo("홍길동");
        assertThat(result.getAccountNumber()).isEqualTo("1234567890");
        then(accountRepository).should().save(any(Account.class));
    }

    @Test
    @DisplayName("계좌 등록 실패 - 중복 계좌번호")
    void createAccount_duplicateAccountNumber_throws() {
        given(accountRepository.existsByAccountNumber("1234567890")).willReturn(true);

        assertThatThrownBy(() ->
                accountService.createAccount(
                        new AccountUseCase.CreateAccountCommand("홍길동", "1234567890", BigDecimal.ZERO))
        ).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("이미 존재하는 계좌번호");
    }

    @Test
    @DisplayName("계좌 삭제 성공")
    void deleteAccount_success() {
        given(accountRepository.findByAccountNumber("1234567890")).willReturn(Optional.of(testAccount));
        given(accountRepository.save(any(Account.class))).willReturn(testAccount);

        assertThatCode(() -> accountService.deleteAccount("1234567890"))
                .doesNotThrowAnyException();

        assertThat(testAccount.isDeleted()).isTrue();
    }

    @Test
    @DisplayName("계좌 삭제 실패 - 존재하지 않는 계좌")
    void deleteAccount_notFound_throws() {
        given(accountRepository.findByAccountNumber("0000000000")).willReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.deleteAccount("0000000000"))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    @DisplayName("계좌 조회 성공")
    void getAccount_success() {
        given(accountRepository.findByAccountNumber("1234567890")).willReturn(Optional.of(testAccount));

        Account result = accountService.getAccount("1234567890");

        assertThat(result.getAccountNumber()).isEqualTo("1234567890");
    }
}

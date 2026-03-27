package com.transfer.controller;

import com.transfer.account.entity.Account;
import com.transfer.dto.request.CreateAccountRequest;
import com.transfer.dto.response.AccountResponse;
import com.transfer.dto.response.ApiResponse;
import com.transfer.port.in.AccountUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Tag(name = "계좌 관리", description = "계좌 등록 및 삭제 API")
@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountUseCase accountUseCase;

    @Operation(summary = "계좌 등록", description = "새 계좌를 등록합니다.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        Account account = accountUseCase.createAccount(
                new AccountUseCase.CreateAccountCommand(
                        request.ownerName(),
                        request.accountNumber(),
                        request.initialBalance()
                )
        );
        return ApiResponse.success(AccountResponse.from(account));
    }

    @Operation(summary = "계좌 삭제", description = "계좌를 소프트 삭제합니다.")
    @DeleteMapping("/{accountNumber}")
    public ApiResponse<Void> deleteAccount(@PathVariable String accountNumber) {
        accountUseCase.deleteAccount(accountNumber);
        return ApiResponse.success(null);
    }

    @Operation(summary = "계좌 조회", description = "계좌번호로 계좌 정보를 조회합니다.")
    @GetMapping("/{accountNumber}")
    public ApiResponse<AccountResponse> getAccount(@PathVariable String accountNumber) {
        Account account = accountUseCase.getAccount(accountNumber);
        return ApiResponse.success(AccountResponse.from(account));
    }
}

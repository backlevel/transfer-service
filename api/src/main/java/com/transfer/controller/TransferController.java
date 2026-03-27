package com.transfer.controller;

import com.transfer.dto.request.DepositRequest;
import com.transfer.dto.request.TransferRequest;
import com.transfer.dto.request.WithdrawRequest;
import com.transfer.dto.response.ApiResponse;
import com.transfer.dto.response.TransactionResponse;
import com.transfer.dto.response.TransferResponse;
import com.transfer.port.in.TransferUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "송금 서비스", description = "입금 / 출금 / 이체 API")
@RestController
@RequestMapping("/api/v1/transfers")
@RequiredArgsConstructor
public class TransferController {

    private final TransferUseCase transferUseCase;

    @Operation(summary = "입금", description = "특정 계좌에 금액을 입금합니다.")
    @PostMapping("/deposit")
    public ApiResponse<TransactionResponse> deposit(@Valid @RequestBody DepositRequest request) {
        var tx = transferUseCase.deposit(
                new TransferUseCase.DepositCommand(
                        request.accountNumber(), request.amount(), request.description()));
        return ApiResponse.success(TransactionResponse.from(tx));
    }

    @Operation(summary = "출금", description = "특정 계좌에서 금액을 출금합니다. 일 한도: 1,000,000원")
    @PostMapping("/withdraw")
    public ApiResponse<TransactionResponse> withdraw(@Valid @RequestBody WithdrawRequest request) {
        var tx = transferUseCase.withdraw(
                new TransferUseCase.WithdrawCommand(
                        request.accountNumber(), request.amount(), request.description()));
        return ApiResponse.success(TransactionResponse.from(tx));
    }

    @Operation(summary = "이체", description = "출금 계좌에서 다른 계좌로 이체합니다. 수수료 1%, 일 한도: 3,000,000원")
    @PostMapping("/transfer")
    public ApiResponse<TransferResponse> transfer(@Valid @RequestBody TransferRequest request) {
        var result = transferUseCase.transfer(
                new TransferUseCase.TransferCommand(
                        request.fromAccountNumber(),
                        request.toAccountNumber(),
                        request.amount(),
                        request.description()));
        return ApiResponse.success(TransferResponse.from(result));
    }
}

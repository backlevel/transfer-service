package com.transfer.controller;

import com.transfer.dto.response.ApiResponse;
import com.transfer.dto.response.PageResponse;
import com.transfer.dto.response.TransactionResponse;
import com.transfer.port.in.TransactionQueryUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

@Tag(name = "거래내역 조회", description = "계좌 거래내역 조회 API")
@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionQueryUseCase transactionQueryUseCase;

    @Operation(summary = "거래내역 조회", description = "계좌의 거래내역을 최신순으로 페이징 조회합니다.")
    @GetMapping
    public ApiResponse<PageResponse<TransactionResponse>> getTransactions(
            @Parameter(description = "계좌번호", required = true)
            @RequestParam String accountNumber,
            @Parameter(description = "페이지 번호 (0부터 시작)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "페이지 크기")
            @RequestParam(defaultValue = "20") int size) {

        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = transactionQueryUseCase.getTransactions(accountNumber, pageable)
                .map(TransactionResponse::from);

        return ApiResponse.success(PageResponse.from(result));
    }
}

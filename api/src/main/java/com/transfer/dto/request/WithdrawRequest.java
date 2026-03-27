package com.transfer.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@Schema(description = "출금 요청")
public record WithdrawRequest(
        @Schema(description = "출금 계좌번호", example = "1234567890")
        @NotBlank(message = "계좌번호는 필수입니다.")
        String accountNumber,

        @Schema(description = "출금 금액", example = "30000")
        @NotNull(message = "금액은 필수입니다.")
        @DecimalMin(value = "0.01", message = "금액은 0보다 커야 합니다.")
        BigDecimal amount,

        @Schema(description = "적요", example = "ATM 출금")
        String description
) {}

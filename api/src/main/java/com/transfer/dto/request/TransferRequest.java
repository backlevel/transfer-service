package com.transfer.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@Schema(description = "이체 요청")
public record TransferRequest(
        @Schema(description = "출금 계좌번호", example = "1234567890")
        @NotBlank(message = "출금 계좌번호는 필수입니다.")
        String fromAccountNumber,

        @Schema(description = "입금 계좌번호", example = "0987654321")
        @NotBlank(message = "입금 계좌번호는 필수입니다.")
        String toAccountNumber,

        @Schema(description = "이체 금액 (수수료 1% 별도 부과)", example = "100000")
        @NotNull(message = "금액은 필수입니다.")
        @DecimalMin(value = "0.01", message = "금액은 0보다 커야 합니다.")
        BigDecimal amount,

        @Schema(description = "적요", example = "월세 송금")
        String description
) {}

package com.transfer.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@Schema(description = "계좌 등록 요청")
public record CreateAccountRequest(
        @Schema(description = "예금주명", example = "홍길동")
        @NotBlank(message = "예금주명은 필수입니다.")
        String ownerName,

        @Schema(description = "계좌번호 (미입력 시 자동생성)", example = "1234567890")
        String accountNumber,

        @Schema(description = "초기 잔액 (기본값: 0)", example = "10000")
        @DecimalMin(value = "0", message = "초기 잔액은 0 이상이어야 합니다.")
        BigDecimal initialBalance
) {}

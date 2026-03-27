package com.transfer.dto.response;

import com.transfer.account.entity.Account;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "계좌 정보 응답")
public record AccountResponse(
        @Schema(description = "계좌 ID") Long id,
        @Schema(description = "계좌번호") String accountNumber,
        @Schema(description = "예금주명") String ownerName,
        @Schema(description = "현재 잔액") BigDecimal balance,
        @Schema(description = "생성일시") LocalDateTime createdAt
) {
    public static AccountResponse from(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getOwnerName(),
                account.getBalance(),
                account.getCreatedAt()
        );
    }
}

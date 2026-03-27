package com.transfer.dto.response;

import com.transfer.transaction.entity.Transaction;
import com.transfer.transaction.entity.TransactionType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "거래내역 응답")
public record TransactionResponse(
        @Schema(description = "거래 ID") Long id,
        @Schema(description = "계좌 ID") Long accountId,
        @Schema(description = "거래 유형") TransactionType type,
        @Schema(description = "거래 유형 설명") String typeDescription,
        @Schema(description = "거래 금액") BigDecimal amount,
        @Schema(description = "수수료") BigDecimal fee,
        @Schema(description = "거래 후 잔액") BigDecimal balanceAfter,
        @Schema(description = "상대방 계좌 ID") Long counterpartAccountId,
        @Schema(description = "적요") String description,
        @Schema(description = "거래일시") LocalDateTime createdAt
) {
    public static TransactionResponse from(Transaction tx) {
        return new TransactionResponse(
                tx.getId(),
                tx.getAccountId(),
                tx.getType(),
                tx.getType().getDescription(),
                tx.getAmount(),
                tx.getFee(),
                tx.getBalanceAfter(),
                tx.getCounterpartAccountId(),
                tx.getDescription(),
                tx.getCreatedAt()
        );
    }
}

package com.transfer.transaction.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_transactions_account_id", columnList = "account_id"),
        @Index(name = "idx_transactions_created_at", columnList = "created_at"),
        @Index(name = "idx_transactions_type_account", columnList = "type, account_id, created_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@ToString
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "fee", precision = 19, scale = 2)
    private BigDecimal fee;

    @Column(name = "balance_after", nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    @Column(name = "counterpart_account_id")
    private Long counterpartAccountId;

    @Column(length = 255)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public Transaction(Long accountId, TransactionType type, BigDecimal amount,
                       BigDecimal fee, BigDecimal balanceAfter,
                       Long counterpartAccountId, String description) {
        this.accountId = accountId;
        this.type = type;
        this.amount = amount;
        this.fee = fee != null ? fee : BigDecimal.ZERO;
        this.balanceAfter = balanceAfter;
        this.counterpartAccountId = counterpartAccountId;
        this.description = description;
        this.createdAt = LocalDateTime.now();
    }
}

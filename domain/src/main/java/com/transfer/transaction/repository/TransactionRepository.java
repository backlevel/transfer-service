package com.transfer.transaction.repository;

import com.transfer.transaction.entity.Transaction;
import com.transfer.transaction.entity.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface TransactionRepository {
    Transaction save(Transaction transaction);
    BigDecimal sumAmountByAccountIdAndTypeInAndCreatedAtBetween(
            Long accountId, java.util.List<TransactionType> types,
            LocalDateTime from, LocalDateTime to);
    Page<Transaction> findByAccountIdOrderByCreatedAtDesc(Long accountId, Pageable pageable);
}

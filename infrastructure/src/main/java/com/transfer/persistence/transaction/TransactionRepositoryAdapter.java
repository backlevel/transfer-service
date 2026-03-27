package com.transfer.persistence.transaction;

import com.transfer.transaction.entity.Transaction;
import com.transfer.transaction.entity.TransactionType;
import com.transfer.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class TransactionRepositoryAdapter implements TransactionRepository {

    private final JpaTransactionRepository jpa;

    @Override
    public Transaction save(Transaction transaction) {
        return jpa.save(transaction);
    }

    @Override
    public BigDecimal sumAmountByAccountIdAndTypeInAndCreatedAtBetween(
            Long accountId, List<TransactionType> types,
            LocalDateTime from, LocalDateTime to) {
        return jpa.sumAmountByAccountIdAndTypeInAndCreatedAtBetween(accountId, types, from, to);
    }

    @Override
    public Page<Transaction> findByAccountIdOrderByCreatedAtDesc(Long accountId, Pageable pageable) {
        return jpa.findByAccountIdOrderByCreatedAtDesc(accountId, pageable);
    }
}

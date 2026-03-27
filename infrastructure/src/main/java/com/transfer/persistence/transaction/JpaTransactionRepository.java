package com.transfer.persistence.transaction;

import com.transfer.transaction.entity.Transaction;
import com.transfer.transaction.entity.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface JpaTransactionRepository extends JpaRepository<Transaction, Long> {

    Page<Transaction> findByAccountIdOrderByCreatedAtDesc(Long accountId, Pageable pageable);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t " +
           "WHERE t.accountId = :accountId " +
           "AND t.type IN :types " +
           "AND t.createdAt BETWEEN :from AND :to")
    BigDecimal sumAmountByAccountIdAndTypeInAndCreatedAtBetween(
            @Param("accountId") Long accountId,
            @Param("types") List<TransactionType> types,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);
}

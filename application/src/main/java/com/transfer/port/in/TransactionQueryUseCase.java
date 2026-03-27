package com.transfer.port.in;

import com.transfer.transaction.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TransactionQueryUseCase {
    Page<Transaction> getTransactions(String accountNumber, Pageable pageable);
}

package com.transfer.port.in;

import com.transfer.transaction.entity.Transaction;

import java.math.BigDecimal;

public interface TransferUseCase {
    Transaction deposit(DepositCommand command);
    Transaction withdraw(WithdrawCommand command);
    TransferResult transfer(TransferCommand command);

    record DepositCommand(String accountNumber, BigDecimal amount, String description) {}
    record WithdrawCommand(String accountNumber, BigDecimal amount, String description) {}
    record TransferCommand(String fromAccountNumber, String toAccountNumber, BigDecimal amount, String description) {}
    record TransferResult(Transaction senderTransaction, Transaction receiverTransaction, BigDecimal fee) {}
}

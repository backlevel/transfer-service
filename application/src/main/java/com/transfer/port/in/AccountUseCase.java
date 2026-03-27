package com.transfer.port.in;

import com.transfer.account.entity.Account;

public interface AccountUseCase {
    Account createAccount(CreateAccountCommand command);
    void deleteAccount(String accountNumber);
    Account getAccount(String accountNumber);

    record CreateAccountCommand(String ownerName, String accountNumber, java.math.BigDecimal initialBalance) {}
}

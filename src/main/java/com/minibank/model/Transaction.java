package com.minibank.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * One row of the transactions table, plus the names of the people involved.
 * otherAccountId and otherHolderName are null unless this is a transfer.
 */
public record Transaction(
        int id,
        int accountId,
        String holderName,
        TransactionType type,
        BigDecimal amount,
        BigDecimal balanceAfter,
        Integer otherAccountId,
        String otherHolderName,
        LocalDateTime createdAt) {
}

package com.minibank.model;

/** The kinds of money movement. The names must match chk_type in schema.sql. */
public enum TransactionType {
    DEPOSIT,
    WITHDRAW,
    TRANSFER_IN,
    TRANSFER_OUT
}

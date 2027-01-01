package com.minibank.model;

import java.math.BigDecimal;

/** One row of the accounts table, as a Java object. */
public record Account(int id, String holderName, BigDecimal balance) {
}

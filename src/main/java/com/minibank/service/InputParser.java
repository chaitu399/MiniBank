package com.minibank.service;

import java.math.BigDecimal;

/** Turns typed text into safe values. The menu and the website both use it. */
public final class InputParser {

    private InputParser() {
    }

    public static int accountNumber(String text) throws BankException {
        try {
            int number = Integer.parseInt(text.strip());
            if (number > 0) {
                return number;
            }
        } catch (NumberFormatException e) {
            // Not a whole number, so fall through to the message below.
        }
        throw new BankException("Account number must be a whole number, like 2.");
    }

    public static BigDecimal amount(String text) throws BankException {
        String value = text.strip();
        // Digits with an optional decimal part. This refuses "1e9", "1,000" and "abc".
        // BankService checks the sign, the decimal places and the limit.
        if (!value.matches("-?[0-9]{1,20}(\\.[0-9]{1,20})?")) {
            throw new BankException("Amount must be a number, like 500 or 99.50.");
        }
        return new BigDecimal(value);
    }
}

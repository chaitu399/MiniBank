package com.minibank.web;

import com.minibank.model.Account;
import com.minibank.model.Transaction;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Writes our objects as JSON text, the format the web page reads.
 * Money is sent as text ("99.50") so that it stays exact.
 */
final class Json {

    private Json() {
    }

    static String account(Account a) {
        return "{\"id\":" + a.id()
                + ",\"name\":" + text(a.holderName())
                + ",\"balance\":" + text(a.balance().toPlainString()) + "}";
    }

    static String transaction(Transaction t) {
        return "{\"id\":" + t.id()
                + ",\"accountId\":" + t.accountId()
                + ",\"name\":" + text(t.holderName())
                + ",\"type\":" + text(t.type().name())
                + ",\"amount\":" + text(t.amount().toPlainString())
                + ",\"balanceAfter\":" + text(t.balanceAfter().toPlainString())
                + ",\"otherId\":" + t.otherAccountId()
                + ",\"otherName\":" + text(t.otherHolderName())
                + ",\"time\":" + text(t.createdAt().toString()) + "}";
    }

    static String accounts(List<Account> accounts) {
        return accounts.stream().map(Json::account).collect(Collectors.joining(",", "[", "]"));
    }

    static String transactions(List<Transaction> transactions) {
        return transactions.stream().map(Json::transaction).collect(Collectors.joining(",", "[", "]"));
    }

    static String error(String message) {
        return "{\"error\":" + text(message) + "}";
    }

    /** Puts quotes around a value and escapes characters that are special in JSON. */
    private static String text(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder out = new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            if (c == '"' || c == '\\') {
                out.append('\\').append(c);
            } else if (c < 0x20) {
                out.append(String.format("\\u%04x", (int) c));
            } else {
                out.append(c);
            }
        }
        return out.append('"').toString();
    }
}

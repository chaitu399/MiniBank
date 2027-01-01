package com.minibank.dao;

import com.minibank.model.Transaction;
import com.minibank.model.TransactionType;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** The only class that runs SQL on the transactions table. */
public class TransactionDao {

    // The joins look up the names, because the transactions table stores only account numbers.
    private static final String SELECT = """
            SELECT t.transaction_id, t.account_id, a.holder_name, t.type, t.amount,
                   t.balance_after, t.other_account_id, o.holder_name AS other_holder_name, t.created_at
            FROM transactions t
            JOIN accounts a ON a.account_id = t.account_id
            LEFT JOIN accounts o ON o.account_id = t.other_account_id
            """;

    /** Adds one history row. otherAccountId is null unless this is a transfer. */
    public void insert(Connection connection, int accountId, TransactionType type,
                       BigDecimal amount, BigDecimal balanceAfter,
                       Integer otherAccountId) throws SQLException {
        String sql = "INSERT INTO transactions (account_id, type, amount, balance_after, other_account_id)"
                + " VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, accountId);
            statement.setString(2, type.name());
            statement.setBigDecimal(3, amount);
            statement.setBigDecimal(4, balanceAfter);
            statement.setObject(5, otherAccountId, Types.INTEGER);
            statement.executeUpdate();
        }
    }

    /** The newest rows of every account, newest first. */
    public List<Transaction> findLatest(Connection connection, int limit) throws SQLException {
        String sql = SELECT + "ORDER BY t.transaction_id DESC LIMIT ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            return read(statement);
        }
    }

    /** The newest rows of one account, newest first. */
    public List<Transaction> findLatestByAccount(Connection connection, int accountId, int limit)
            throws SQLException {
        String sql = SELECT + "WHERE t.account_id = ? ORDER BY t.transaction_id DESC LIMIT ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, accountId);
            statement.setInt(2, limit);
            return read(statement);
        }
    }

    private List<Transaction> read(PreparedStatement statement) throws SQLException {
        List<Transaction> transactions = new ArrayList<>();
        try (ResultSet row = statement.executeQuery()) {
            while (row.next()) {
                transactions.add(new Transaction(
                        row.getInt("transaction_id"),
                        row.getInt("account_id"),
                        row.getString("holder_name"),
                        TransactionType.valueOf(row.getString("type")),
                        row.getBigDecimal("amount"),
                        row.getBigDecimal("balance_after"),
                        row.getObject("other_account_id", Integer.class),
                        row.getString("other_holder_name"),
                        row.getObject("created_at", LocalDateTime.class)));
            }
        }
        return transactions;
    }
}

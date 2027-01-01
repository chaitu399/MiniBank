package com.minibank.dao;

import com.minibank.model.TransactionType;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

/** The only class that runs SQL on the transactions table. */
public class TransactionDao {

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
}

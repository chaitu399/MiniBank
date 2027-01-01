package com.minibank.dao;

import com.minibank.model.Account;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The only class that runs SQL on the accounts table. */
public class AccountDao {

    /** Adds an account with balance 0.00 and returns its new id. */
    public int insert(Connection connection, String holderName) throws SQLException {
        String sql = "INSERT INTO accounts (holder_name) VALUES (?)";
        try (PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, holderName);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("MySQL did not return an account id.");
                }
                return keys.getInt(1);
            }
        }
    }

    public List<Account> findAll(Connection connection) throws SQLException {
        String sql = "SELECT account_id, holder_name, balance FROM accounts ORDER BY account_id";
        List<Account> accounts = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet row = statement.executeQuery()) {
            while (row.next()) {
                accounts.add(toAccount(row));
            }
        }
        return accounts;
    }

    /** Returns an empty Optional when no account has this id. */
    public Optional<Account> findById(Connection connection, int id) throws SQLException {
        return find(connection, id, "SELECT account_id, holder_name, balance FROM accounts WHERE account_id = ?");
    }

    /**
     * Same as findById, but locks the row until commit or rollback, so two
     * withdrawals at the same moment cannot both spend the same money.
     */
    public Optional<Account> findByIdAndLock(Connection connection, int id) throws SQLException {
        return find(connection, id,
                "SELECT account_id, holder_name, balance FROM accounts WHERE account_id = ? FOR UPDATE");
    }

    public void updateBalance(Connection connection, int id, BigDecimal newBalance) throws SQLException {
        String sql = "UPDATE accounts SET balance = ? WHERE account_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, newBalance);
            statement.setInt(2, id);
            statement.executeUpdate();
        }
    }

    private Optional<Account> find(Connection connection, int id, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                return Optional.of(toAccount(row));
            }
        }
    }

    private Account toAccount(ResultSet row) throws SQLException {
        return new Account(
                row.getInt("account_id"),
                row.getString("holder_name"),
                row.getBigDecimal("balance"));
    }
}

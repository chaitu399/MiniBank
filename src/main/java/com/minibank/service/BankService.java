package com.minibank.service;

import com.minibank.dao.AccountDao;
import com.minibank.dao.TransactionDao;
import com.minibank.db.Database;
import com.minibank.model.Account;
import com.minibank.model.Transaction;
import com.minibank.model.TransactionType;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** The bank's rules. It checks the input, then asks the DAO to do the SQL. */
public class BankService {

    /** History shows at most this many of the newest rows. */
    public static final int HISTORY_LIMIT = 100;

    private static final int MAX_NAME_LENGTH = 100; // same as holder_name in schema.sql
    private static final BigDecimal MAX_MONEY = new BigDecimal("9999999999999.99"); // largest DECIMAL(15,2)

    private final Database database;
    private final AccountDao accountDao;
    private final TransactionDao transactionDao;

    public BankService(Database database) {
        this(database, new AccountDao(), new TransactionDao());
    }

    /** Lets a test pass in a DAO that fails on purpose, to check the rollback. */
    public BankService(Database database, AccountDao accountDao, TransactionDao transactionDao) {
        this.database = database;
        this.accountDao = accountDao;
        this.transactionDao = transactionDao;
    }

    public Account createAccount(String holderName) throws BankException, SQLException {
        String name = holderName.strip().replaceAll("\\s+", " ");
        if (name.isEmpty()) {
            throw new BankException("Name cannot be empty.");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new BankException("Name cannot be longer than " + MAX_NAME_LENGTH + " letters.");
        }
        // Starts with a letter, then letters, spaces, dots, hyphens and apostrophes.
        // \p{L} is a letter in any language, and \p{M} is an accent or vowel sign.
        if (!name.matches("\\p{L}[\\p{L}\\p{M} .'\u2019-]*")) {
            throw new BankException("Name can have only letters, spaces, dots, hyphens and apostrophes.");
        }

        try (Connection connection = database.getConnection()) {
            int id = accountDao.insert(connection, name);
            return findAccount(connection, id);
        }
    }

    public Account getAccount(int id) throws BankException, SQLException {
        try (Connection connection = database.getConnection()) {
            return findAccount(connection, id);
        }
    }

    public List<Account> getAllAccounts() throws SQLException {
        try (Connection connection = database.getConnection()) {
            return accountDao.findAll(connection);
        }
    }

    /** One account's history, newest first. */
    public List<Transaction> getHistory(int accountId) throws BankException, SQLException {
        try (Connection connection = database.getConnection()) {
            findAccount(connection, accountId); // gives a clear message if it does not exist
            return transactionDao.findLatestByAccount(connection, accountId, HISTORY_LIMIT);
        }
    }

    /** The whole bank's history, newest first. */
    public List<Transaction> getAllHistory() throws SQLException {
        try (Connection connection = database.getConnection()) {
            return transactionDao.findLatest(connection, HISTORY_LIMIT);
        }
    }

    public Account deposit(int id, BigDecimal amount) throws BankException, SQLException {
        return changeBalance(id, TransactionType.DEPOSIT, amount);
    }

    public Account withdraw(int id, BigDecimal amount) throws BankException, SQLException {
        return changeBalance(id, TransactionType.WITHDRAW, amount);
    }

    /** Moves money between two accounts. Returns the sender's account after the transfer. */
    public Account transfer(int fromId, int toId, BigDecimal amount) throws BankException, SQLException {
        checkAmount(amount);
        if (fromId == toId) {
            throw new BankException("Choose two different accounts.");
        }

        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false); // the database transaction starts here
            try {
                // Always lock the smaller number first. Otherwise two opposite transfers
                // could each hold one account and wait for the other (a deadlock).
                Account first = lockAccount(connection, Math.min(fromId, toId));
                Account second = lockAccount(connection, Math.max(fromId, toId));
                Account from = fromId < toId ? first : second;
                Account to = fromId < toId ? second : first;

                Account sender = applyChange(connection, from, TransactionType.TRANSFER_OUT, amount, toId);
                applyChange(connection, to, TransactionType.TRANSFER_IN, amount, fromId);

                connection.commit(); // two balances and two history rows are saved together
                return sender;
            } catch (BankException | SQLException | RuntimeException e) {
                connection.rollback(); // nothing is saved, for either account
                throw e;
            }
        }
    }

    /** Saves the new balance and its history row together, or saves neither. */
    private Account changeBalance(int id, TransactionType type, BigDecimal amount)
            throws BankException, SQLException {
        checkAmount(amount);

        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false); // the database transaction starts here
            try {
                Account account = lockAccount(connection, id);
                Account updated = applyChange(connection, account, type, amount, null);

                connection.commit(); // both changes are saved together
                return updated;
            } catch (BankException | SQLException | RuntimeException e) {
                connection.rollback(); // neither change is saved
                throw e;
            }
        }
    }

    /** Updates one balance and adds its history row. The caller must commit or roll back. */
    private Account applyChange(Connection connection, Account account, TransactionType type,
                                BigDecimal amount, Integer otherAccountId)
            throws BankException, SQLException {
        BigDecimal newBalance = switch (type) {
            case DEPOSIT, TRANSFER_IN -> account.balance().add(amount);
            case WITHDRAW, TRANSFER_OUT -> account.balance().subtract(amount);
        };
        checkNewBalance(account, newBalance);

        accountDao.updateBalance(connection, account.id(), newBalance);
        transactionDao.insert(connection, account.id(), type, amount, newBalance, otherAccountId);
        return new Account(account.id(), account.holderName(), newBalance);
    }

    private Account lockAccount(Connection connection, int id) throws BankException, SQLException {
        return accountDao.findByIdAndLock(connection, id)
                .orElseThrow(() -> noAccount(id));
    }

    private void checkAmount(BigDecimal amount) throws BankException {
        if (amount.signum() <= 0) {
            throw new BankException("Amount must be more than zero.");
        }
        if (amount.scale() > 2) {
            throw new BankException("Amount can have at most 2 digits after the decimal point.");
        }
        if (amount.compareTo(MAX_MONEY) > 0) {
            throw new BankException("Amount is too large.");
        }
    }

    private void checkNewBalance(Account account, BigDecimal newBalance) throws BankException {
        if (newBalance.signum() < 0) {
            throw new BankException("Not enough balance. Available: Rs. " + account.balance() + ".");
        }
        if (newBalance.compareTo(MAX_MONEY) > 0) {
            throw new BankException("This would take the balance over the bank's limit.");
        }
    }

    private BankException noAccount(int id) {
        return new BankException("No account found with number " + id + ".");
    }

    private Account findAccount(Connection connection, int id) throws BankException, SQLException {
        return accountDao.findById(connection, id)
                .orElseThrow(() -> noAccount(id));
    }
}

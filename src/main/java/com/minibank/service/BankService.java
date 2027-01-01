package com.minibank.service;

import com.minibank.dao.AccountDao;
import com.minibank.dao.TransactionDao;
import com.minibank.db.Database;
import com.minibank.model.Account;
import com.minibank.model.TransactionType;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;

/** The bank's rules. It checks the input, then asks the DAO to do the SQL. */
public class BankService {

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
        String name = holderName.strip();
        if (name.isEmpty()) {
            throw new BankException("Name cannot be empty.");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new BankException("Name cannot be longer than " + MAX_NAME_LENGTH + " letters.");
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

    public Account deposit(int id, BigDecimal amount) throws BankException, SQLException {
        return changeBalance(id, TransactionType.DEPOSIT, amount);
    }

    public Account withdraw(int id, BigDecimal amount) throws BankException, SQLException {
        return changeBalance(id, TransactionType.WITHDRAW, amount);
    }

    /** Saves the new balance and its history row together, or saves neither. */
    private Account changeBalance(int id, TransactionType type, BigDecimal amount)
            throws BankException, SQLException {
        checkAmount(amount);

        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false); // the database transaction starts here
            try {
                Account account = accountDao.findByIdAndLock(connection, id)
                        .orElseThrow(() -> noAccount(id));

                BigDecimal newBalance = type == TransactionType.DEPOSIT
                        ? account.balance().add(amount)
                        : account.balance().subtract(amount);
                checkNewBalance(account, newBalance);

                accountDao.updateBalance(connection, id, newBalance);
                transactionDao.insert(connection, id, type, amount, newBalance);

                connection.commit(); // both changes are saved together
                return new Account(id, account.holderName(), newBalance);
            } catch (BankException | SQLException | RuntimeException e) {
                connection.rollback(); // neither change is saved
                throw e;
            }
        }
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

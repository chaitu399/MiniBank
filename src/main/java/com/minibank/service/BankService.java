package com.minibank.service;

import com.minibank.dao.AccountDao;
import com.minibank.db.Database;
import com.minibank.model.Account;

import java.sql.Connection;
import java.sql.SQLException;

/** The bank's rules. It checks the input, then asks the DAO to do the SQL. */
public class BankService {

    private static final int MAX_NAME_LENGTH = 100; // same as holder_name in schema.sql

    private final Database database;
    private final AccountDao accountDao = new AccountDao();

    public BankService(Database database) {
        this.database = database;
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

    private Account findAccount(Connection connection, int id) throws BankException, SQLException {
        return accountDao.findById(connection, id)
                .orElseThrow(() -> new BankException("No account found with number " + id + "."));
    }
}

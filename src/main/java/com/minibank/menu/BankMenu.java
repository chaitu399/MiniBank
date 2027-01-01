package com.minibank.menu;

import com.minibank.db.Database;
import com.minibank.model.Account;
import com.minibank.model.Transaction;
import com.minibank.service.BankException;
import com.minibank.service.BankService;
import com.minibank.service.InputParser;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

/** Shows the menu, reads what the user types and prints the answers. No SQL here. */
public class BankMenu {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final BankService bank;
    private final Scanner input;

    public BankMenu(BankService bank, Scanner input) {
        this.bank = bank;
        this.input = input;
    }

    public void run() {
        while (true) {
            System.out.println();
            System.out.println("===== MINI BANK =====");
            System.out.println("1. Create account");
            System.out.println("2. Check balance");
            System.out.println("3. Deposit");
            System.out.println("4. Withdraw");
            System.out.println("5. Transfer");
            System.out.println("6. History");
            System.out.println("0. Exit");
            System.out.print("Choose an option: ");

            if (!input.hasNextLine()) {
                return;
            }
            String choice = input.nextLine().strip();

            try {
                switch (choice) {
                    case "1" -> createAccount();
                    case "2" -> checkBalance();
                    case "3" -> deposit();
                    case "4" -> withdraw();
                    case "5" -> transfer();
                    case "6" -> history();
                    case "0" -> {
                        System.out.println("GoodBye.");
                        return;
                    }
                    default -> System.out.println("Please choose a number from the menu.");
                }
            } catch (BankException e) {
                System.out.println("Sorry: " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("Sorry: " + Database.explain(e));
            }
        }
    }

    private void createAccount() throws BankException, SQLException {
        Account account = bank.createAccount(ask("Account holder name: "));
        System.out.println("Account created.");
        print(account);
    }

    private void checkBalance() throws BankException, SQLException {
        print(bank.getAccount(askAccountNumber()));
    }

    private void deposit() throws BankException, SQLException {
        Account account = bank.deposit(askAccountNumber(), askAmount());
        System.out.println("Deposit successful.");
        print(account);
    }

    private void withdraw() throws BankException, SQLException {
        Account account = bank.withdraw(askAccountNumber(), askAmount());
        System.out.println("Withdrawal successful.");
        print(account);
    }

    private void transfer() throws BankException, SQLException {
        int fromId = askAccountNumber("From account number: ");
        int toId = askAccountNumber("To account number: ");
        Account sender = bank.transfer(fromId, toId, askAmount());
        System.out.println("Money Sent.");
        print(sender);
    }

    private void history() throws BankException, SQLException {
        List<Transaction> transactions = bank.getHistory(askAccountNumber());
        if (transactions.isEmpty()) {
            System.out.println("No transactions yet.");
            return;
        }
        System.out.printf("%-17s %-13s %17s %17s  %s%n", "Date", "Type", "Amount", "Balance", "Other account");
        for (Transaction t : transactions) {
            String other = t.otherAccountId() == null ? "-" : t.otherAccountId() + " " + t.otherHolderName();
            System.out.printf("%-17s %-13s %17s %17s  %s%n",
                    DATE.format(t.createdAt()), t.type(), t.amount(), t.balanceAfter(), other);
        }
        if (transactions.size() == BankService.HISTORY_LIMIT) {
            System.out.println("Showing the latest " + BankService.HISTORY_LIMIT + " transactions.");
        }
    }

    private BigDecimal askAmount() throws BankException {
        return InputParser.amount(ask("Amount in Rs.: "));
    }

    private int askAccountNumber() throws BankException {
        return askAccountNumber("Account number: ");
    }

    private int askAccountNumber(String question) throws BankException {
        return InputParser.accountNumber(ask(question));
    }

    private String ask(String question) {
        System.out.print(question);
        return input.hasNextLine() ? input.nextLine() : "";
    }

    private void print(Account account) {
        System.out.println("Account number : " + account.id());
        System.out.println("Account holder : " + account.holderName());
        System.out.println("Balance        : Rs. " + account.balance());
    }
}

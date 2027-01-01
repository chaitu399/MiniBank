package com.minibank.menu;

import com.minibank.db.Database;
import com.minibank.model.Account;
import com.minibank.service.BankException;
import com.minibank.service.BankService;

import java.sql.SQLException;
import java.util.Scanner;

/** Shows the menu, reads what the user types and prints the answers. No SQL here. */
public class BankMenu {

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
                    case "0" -> {
                        System.out.println("GoodBye.");
                        return;
                    }
                    default -> System.out.println("Please choose 1, 2 or 0.");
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

    private int askAccountNumber() throws BankException {
        String text = ask("Account number: ").strip();
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new BankException("Account number must be a whole number, like 1.");
        }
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

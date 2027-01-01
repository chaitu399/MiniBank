# Mini Bank

A small bank written in plain Java, JDBC and MySQL. You can use it from a console menu or from a website that runs on your own computer. Both use the same Java code for the bank rules.

This is a student practice project. The people and the money are made up.

![The Mini Bank website](docs/website.png)

## What it can do

- Create an account and check its balance
- Deposit, withdraw and transfer money
- Show the history of one account
- Show every account and transaction on the website, refreshed every 3 seconds

## Rules it follows

- The balance never goes below zero. Java checks this, and so does a `CHECK` rule in MySQL.
- Zero and negative amounts are refused.
- A balance change and its history row are saved in one database transaction. If anything fails, both are rolled back.
- A transfer changes two balances and adds two history rows. All four are saved together, or none are.
- Accounts are locked with `SELECT ... FOR UPDATE` while money moves, so two withdrawals at the same moment cannot spend the same money.
- Every SQL statement uses `PreparedStatement`. Money is `BigDecimal` in Java and `DECIMAL(15,2)` in MySQL.

## What you need

- JDK 21 or newer
- MySQL 8.0.16 or newer, because older versions ignore `CHECK` rules
- An IDE with Maven support, such as Spring Tool Suite, Eclipse or IntelliJ IDEA

There is no Spring in this project. The only library is the MySQL driver, Connector/J.

## Set it up

1. Clone this repository and import it into your IDE as an existing Maven project. This downloads the MySQL driver.
2. Copy `db.properties.example` to a new file named `db.properties`.
3. Type your MySQL username and password in `db.properties`. Git ignores this file, so your password stays on your computer.

The program creates the `minibank` database and its tables the first time it runs.

## Run it

On Windows, double-click one of these files:

- `start-website.bat` starts the website and opens http://localhost:8090
- `start-console.bat` starts the console menu

Close the window to stop the program.

From an IDE, run `WebApp.java` for the website or `App.java` for the console menu.

The website accepts connections only from your own computer. It has no login, so do not put it on the internet.

## How the code is organised

```
Console:  App    -> BankMenu  --\
                                 >-- BankService --> DAOs --> JDBC driver --> MySQL
Website:  WebApp -> WebServer --/
```

| Package | Job |
|---|---|
| `menu` | Shows the console menu and reads what the user types |
| `web` | Answers requests from the web page |
| `service` | Checks the bank rules and controls database transactions |
| `dao` | Runs the SQL |
| `db` | Opens connections and creates the tables |
| `model` | Holds data, such as one account or one transaction |

The web page itself is in `src/main/resources/web`.

## Tables

**accounts**: `account_id`, `holder_name`, `balance`, `created_at`

**transactions**: `transaction_id`, `account_id`, `type`, `amount`, `balance_after`, `other_account_id`, `created_at`

`type` is `DEPOSIT`, `WITHDRAW`, `TRANSFER_OUT` or `TRANSFER_IN`. `other_account_id` is filled in only for transfers. The full design is in [schema.sql](src/main/resources/schema.sql).

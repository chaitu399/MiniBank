"use strict";

// The page asks Java for the latest rows this often, so a transaction made
// in the console menu or in another tab also appears here.
const REFRESH_MS = 3000;
const HISTORY_LIMIT = 100; // same as BankService.HISTORY_LIMIT

const byId = (id) => document.getElementById(id);
const moneyForm = byId("money-form");
const accountForm = byId("account-form");

const rupees = new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR" });
const dateTime = new Intl.DateTimeFormat("en-IN", {
  day: "2-digit", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit", second: "2-digit",
});

let accounts = [];
let selectedId = null;   // null means all accounts
let lastAccounts = "";   // the last answers, so we redraw only when something changed
let lastHistory = "";
let newestSeenId = null; // highest transaction id already shown, used to highlight new rows
let latestRefresh = 0;

/* ---------- Talking to the Java server ---------- */

async function request(url, form) {
  let response;
  try {
    response = await fetch(url, form ? { method: "POST", body: new URLSearchParams(form) } : undefined);
  } catch {
    throw new Error("The Mini Bank server is not running.");
  }
  const data = await response.json();
  if (!response.ok) {
    throw new Error(data.error);
  }
  return data;
}

async function refresh() {
  const turn = ++latestRefresh;
  const filter = selectedId === null ? "" : "?account=" + selectedId;
  try {
    const [newAccounts, history] = await Promise.all([
      request("/api/accounts"),
      request("/api/transactions" + filter),
    ]);
    if (turn !== latestRefresh) {
      return; // a newer refresh has started, so this answer is old
    }
    showAccounts(newAccounts);
    showHistory(history);
    showConnection("Connected to MySQL", false);
  } catch (error) {
    if (turn === latestRefresh) {
      showConnection(error.message, true);
    }
  }
}

/* ---------- Drawing the page ---------- */

// textContent never runs HTML, so a name can never add code to the page.
function element(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined) node.textContent = text;
  return node;
}

function showConnection(text, down) {
  const node = byId("connection");
  if (node.textContent !== text) node.textContent = text;
  node.classList.toggle("down", down);
}

function showAccounts(list) {
  const answer = JSON.stringify([list, selectedId]);
  if (answer === lastAccounts) return;
  lastAccounts = answer;
  accounts = list;

  const focusedId = document.activeElement?.dataset?.accountId;
  const rows = list.map((account) => {
    const button = element("button", "account");
    button.type = "button";
    button.dataset.accountId = account.id;
    button.setAttribute("aria-pressed", String(account.id === selectedId));
    button.append(
      element("span", "name", account.name),
      element("span", "number", "Account " + account.id),
      element("span", "balance", rupees.format(account.balance)),
    );
    button.addEventListener("click", () => select(account.id === selectedId ? null : account.id));
    const item = element("li");
    item.append(button);
    return item;
  });
  byId("account-list").replaceChildren(...(rows.length ? rows : [element("li", "empty", "No accounts yet. Open one below.")]));
  if (focusedId) {
    document.querySelector(`[data-account-id="${focusedId}"]`)?.focus();
  }

  fillSelect(byId("account"));
  fillSelect(byId("to"));
  byId("money-button").disabled = list.length === 0;
}

function fillSelect(select) {
  const chosen = select.value;
  const blank = element("option", "", "Choose account");
  blank.value = "";
  select.replaceChildren(blank, ...accounts.map((account) => {
    const option = element("option", "", account.name + " (" + account.id + ")");
    option.value = account.id;
    return option;
  }));
  select.value = chosen;
}

function details(t) {
  switch (t.type) {
    case "DEPOSIT": return "Deposit";
    case "WITHDRAW": return "Withdrawal";
    case "TRANSFER_OUT": return "Transfer to " + t.otherName + " (" + t.otherId + ")";
    case "TRANSFER_IN": return "Transfer from " + t.otherName + " (" + t.otherId + ")";
    default: return t.type;
  }
}

function showHistory(list) {
  const account = accounts.find((a) => a.id === selectedId);
  byId("history-title").textContent = account ? "Transactions for " + account.name : "All transactions";
  byId("show-all").hidden = !account;

  const answer = JSON.stringify([list, selectedId]);
  if (answer === lastHistory) return;
  lastHistory = answer;

  const rows = list.map((t) => {
    const moneyOut = t.type === "WITHDRAW" || t.type === "TRANSFER_OUT";
    const amount = rupees.format(t.amount);
    const row = element("tr", newestSeenId !== null && t.id > newestSeenId ? "new" : "");
    row.append(
      element("td", "id", t.id),
      element("td", "time", dateTime.format(new Date(t.time))),
      element("td", "", t.name + " (" + t.accountId + ")"),
      element("td", "", details(t)),
      element("td", "num", moneyOut ? amount : ""),
      element("td", "num", moneyOut ? "" : amount),
      element("td", "num", rupees.format(t.balanceAfter)),
    );
    return row;
  });
  if (rows.length === 0) {
    const cell = element("td", "", "No transactions yet.");
    cell.colSpan = 7;
    const row = element("tr");
    row.append(cell);
    rows.push(row);
  }
  byId("history").replaceChildren(...rows);
  byId("history-note").textContent = "Read from the transactions table in MySQL, newest first."
    + (list.length === HISTORY_LIMIT ? " Showing the latest " + HISTORY_LIMIT + "." : "");

  newestSeenId = Math.max(newestSeenId ?? 0, ...list.map((t) => t.id));
}

function select(id) {
  selectedId = id;
  if (id !== null) {
    byId("account").value = id;
    showMessage(byId("money-message"), "", false);
  }
  refresh();
}

/* ---------- Forms ---------- */

function showMessage(node, text, isError) {
  node.textContent = text;
  node.classList.toggle("error", isError);
}

const kinds = {
  deposit: { button: "Deposit", label: "To account" },
  withdraw: { button: "Withdraw", label: "From account" },
  transfer: { button: "Transfer", label: "From account" },
};

function showKind() {
  const kind = moneyForm.elements.kind.value;
  byId("money-button").textContent = kinds[kind].button;
  byId("account-label").textContent = kinds[kind].label;
  byId("to-field").hidden = kind !== "transfer";
}

// The button stays disabled until Java answers, so a double click cannot pay twice.
async function submit(form, message, send) {
  const button = form.querySelector("button[type=submit]");
  if (button.disabled) return;
  button.disabled = true;
  try {
    showMessage(message, await send(), false);
    await refresh();
  } catch (error) {
    showMessage(message, error.message, true);
  } finally {
    button.disabled = false;
  }
}

moneyForm.addEventListener("submit", (event) => {
  event.preventDefault();
  submit(moneyForm, byId("money-message"), async () => {
    const { kind, account, to, amount } = Object.fromEntries(new FormData(moneyForm));
    if (!account || (kind === "transfer" && !to)) {
      throw new Error("Choose an account.");
    }
    const form = kind === "transfer" ? { account, to, amount } : { account, amount };
    const updated = await request("/api/" + kind, form);
    byId("amount").value = "";
    const done = { deposit: "Deposit saved.", withdraw: "Withdrawal saved.", transfer: "Transfer saved." }[kind];
    return done + " " + updated.name + " now has " + rupees.format(updated.balance) + ".";
  });
});

accountForm.addEventListener("submit", (event) => {
  event.preventDefault();
  submit(accountForm, byId("account-message"), async () => {
    const account = await request("/api/accounts", { name: byId("new-name").value });
    accountForm.reset();
    return "Account " + account.id + " opened for " + account.name + ".";
  });
});

// Changing a form clears its old message, which may no longer be true.
moneyForm.addEventListener("input", () => {
  showMessage(byId("money-message"), "", false);
  showKind();
});
accountForm.addEventListener("input", () => showMessage(byId("account-message"), "", false));
byId("show-all").addEventListener("click", () => select(null));

showKind();
refresh();
setInterval(() => { if (!document.hidden) refresh(); }, REFRESH_MS);
document.addEventListener("visibilitychange", () => { if (!document.hidden) refresh(); });

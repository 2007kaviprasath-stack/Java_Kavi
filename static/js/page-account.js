
import api from "../api/bankApi.js";
import { bootShell } from "./shell-boot.js";

import "../components/AppShell/AppShell.js";
import "../components/KpiCard/KpiCard.js";
import "../components/StatementLedger/StatementLedger.js";

bootShell();

const num =
    new URLSearchParams(window.location.search).get("account") ||
    "ACC1001";

const ledger = document.getElementById("ledger");
const minCard = document.getElementById("acc-min");

async function load() {
    try {
        const [account, transactions] = await Promise.all([
            api.accounts.get(num),
            api.accounts.transactions(num)
        ]);

        document.getElementById("account-title").textContent =
            `${account.accountType === "SAVINGS" ? "Savings" : "Current"} · ${account.accountNumber}`;

        document.getElementById("acc-balance").data = {
            value: account.balance,
            loading: false
        };

        document.getElementById("acc-owner").data = {
            value: account.customerName || "Unknown",
            loading: false
        };

        if (account.accountType === "SAVINGS") {
            minCard.setAttribute("label", "Minimum balance");

            minCard.data = {
                value: 1000,
                loading: false
            };
        } else {
            minCard.setAttribute("label", "Overdraft limit");

            minCard.data = {
                value: account.overdraftLimit || 0,
                loading: false
            };
        }

        ledger.transactions = transactions;

    } catch (error) {
        console.error("Account loading failed:", error);

        document.getElementById("account-title").textContent =
            error.message || "Failed to load account.";

        document.getElementById("acc-balance").data = {
            loading: false
        };

        document.getElementById("acc-owner").data = {
            loading: false
        };

        minCard.data = {
            loading: false
        };

        ledger.transactions = [];
    }
}

load();

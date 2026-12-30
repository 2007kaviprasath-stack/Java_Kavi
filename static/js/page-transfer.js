
import api from "../api/bankApi.js";
import { bootShell } from "./shell-boot.js";

import "../components/AppShell/AppShell.js";
import "../components/TransferFormCard/TransferFormCard.js";

bootShell();

const card = document.getElementById("transfer");
const out = document.getElementById("last-transfer");

async function loadAccounts() {
    try {
        const accounts = await api.accounts.list();
        card.accounts = accounts;
    } catch (error) {
        console.error("Failed to load accounts:", error);

        out.textContent =
            `✖ ${error.message || "Failed to load accounts."}`;
    }
}

card.addEventListener("transfer-success", async (e) => {
    try {
        const result = e.detail.result;

        out.textContent =
            `✔ ${result.message || "Transfer successful"} — ` +
            `${result.amount}`;

        await loadAccounts();

    } catch (error) {
        console.error("Transfer update error:", error);

        out.textContent =
            `✖ ${error.message || "Failed to refresh accounts."}`;
    }
});

card.addEventListener("transfer-error", (e) => {
    out.textContent =
        `✖ ${e.detail.code || "ERROR"}: ` +
        `${e.detail.message || "Transfer failed."}`;
});

loadAccounts();

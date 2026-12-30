import api from "../api/bankApi.js";
import ui from "../js/ui.js";
import { sessionStore } from "../auth/sessionStore.js";

import "../components/KpiCard/KpiCard.js";
import "../components/AccountsTable/AccountsTable.js";

export function AccountsPage({ outlet, query, router }) {
    const canCreate = sessionStore.hasRole("ADMIN", "TELLER");
    const customer = sessionStore.getCustomer();
    const firstName = (customer?.name || "there").split(/\s+/)[0];

    outlet.innerHTML = `
        ${query.get("denied") === "1"
            ? `<div class="banner banner--error"
                     role="alert" style="margin-bottom:16px;">
                   Access denied for your role
                   (<strong>${sessionStore.getRole()}</strong>).
               </div>`
            : ""}

        <div class="page-header">
            <div>
                <h1 class="page-title">Accounts Dashboard</h1>
                <p class="page-subtitle">
                    Welcome back, ${firstName}. Here is your live balance overview.
                </p>
            </div>

            <div class="page-actions">
                <button class="btn btn-secondary" id="btn-refresh" type="button">
                    ↻ Refresh
                </button>
                ${canCreate
                    ? `<button class="btn btn-secondary" id="btn-ops" type="button">
                           ⇄ Transfer
                       </button>
                       <button class="btn" id="btn-open" type="button">
                           + New account
                       </button>`
                    : ""}
            </div>
        </div>

        <section class="grid grid-4" style="margin-bottom:20px;">
            <kpi-card id="kpi-total"
                      label="Total balance"
                      style="--accent:#2563eb;"
                      currency="$" loading></kpi-card>

            <kpi-card id="kpi-accounts"
                      label="Active accounts"
                      style="--accent:#0f294a;"
                      loading></kpi-card>

            <kpi-card id="kpi-savings"
                      label="Savings balance"
                      style="--accent:#0284c7;"
                      currency="$" loading></kpi-card>

            <kpi-card id="kpi-current"
                      label="Current balance"
                      style="--accent:#10b981;"
                      currency="$" loading></kpi-card>
        </section>

        <section class="mix-card" id="mix-card" hidden>
            <div class="mix-header">
                <span class="mix-title">Portfolio mix</span>
                <span class="mix-legend">
                    <span><i class="mix-dot savings"></i>Savings <strong id="mix-sav-pct">0%</strong></span>
                    <span><i class="mix-dot current"></i>Current <strong id="mix-cur-pct">0%</strong></span>
                </span>
            </div>
            <div class="mix-track" role="img" aria-label="Savings and current balance split">
                <div class="mix-segment savings" id="mix-sav-bar" style="width:0%"></div>
                <div class="mix-segment current" id="mix-cur-bar" style="width:0%"></div>
            </div>
        </section>

        <accounts-table id="table"
                        no-create
                        loading></accounts-table>
    `;

    const table = outlet.querySelector("#table");
    const mixCard = outlet.querySelector("#mix-card");
    const refreshBtn = outlet.querySelector("#btn-refresh");
    const openBtn = outlet.querySelector("#btn-open");
    const opsBtn = outlet.querySelector("#btn-ops");

    const onSelect = (e) =>
        router.navigate(
            `/accounts/${encodeURIComponent(e.detail.accountNumber)}/statement`
        );

    const onCreate = () => router.navigate("/accounts/new");
    const onOps = () => router.navigate("/operations");

    const loadAccounts = async () => {
        if (refreshBtn) refreshBtn.disabled = true;
        table.removeAttribute("error");
        table.setAttribute("loading", "");

        try {
            const accounts = await api.accounts.list();

            const total = accounts.reduce(
                (s, a) => s + Number(a.balance || 0), 0
            );

            const savings = accounts
                .filter(a => a.accountType === "SAVINGS")
                .reduce((s, a) => s + Number(a.balance || 0), 0);

            const current = total - savings;

            outlet.querySelector("#kpi-total").data = {
                value: total,
                loading: false
            };

            outlet.querySelector("#kpi-accounts").data = {
                value: accounts.length,
                loading: false
            };

            outlet.querySelector("#kpi-savings").data = {
                value: savings,
                loading: false
            };

            outlet.querySelector("#kpi-current").data = {
                value: current,
                loading: false
            };

            if (total > 0) {
                const savPct = Math.round((savings / total) * 100);
                const curPct = Math.max(0, 100 - savPct);

                outlet.querySelector("#mix-sav-pct").textContent =
                    `${savPct}% (${ui.money(savings)})`;
                outlet.querySelector("#mix-cur-pct").textContent =
                    `${curPct}% (${ui.money(current)})`;
                outlet.querySelector("#mix-sav-bar").style.width = `${savPct}%`;
                outlet.querySelector("#mix-cur-bar").style.width = `${curPct}%`;
                mixCard.hidden = false;
            } else {
                mixCard.hidden = true;
            }

            table.removeAttribute("loading");
            table.accounts = accounts;

        } catch (err) {
            ["kpi-total", "kpi-accounts", "kpi-savings", "kpi-current"]
                .forEach(id => {
                    outlet.querySelector("#" + id).data = {
                        loading: false
                    };
                });

            mixCard.hidden = true;
            table.removeAttribute("loading");
            table.setAttribute(
                "error",
                err.message || "Failed to load accounts."
            );
        } finally {
            if (refreshBtn) refreshBtn.disabled = false;
        }
    };

    table.addEventListener("select-statement", onSelect);
    table.addEventListener("open-create", onCreate);
    refreshBtn?.addEventListener("click", loadAccounts);
    openBtn?.addEventListener("click", onCreate);
    opsBtn?.addEventListener("click", onOps);

    loadAccounts();

    return () => {
        table.removeEventListener("select-statement", onSelect);
        table.removeEventListener("open-create", onCreate);
        refreshBtn?.removeEventListener("click", loadAccounts);
        openBtn?.removeEventListener("click", onCreate);
        opsBtn?.removeEventListener("click", onOps);
    };
}

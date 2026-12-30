
import api from "../api/bankApi.js";
import forms from "../js/forms.js";
import ui from "../js/ui.js";
import "../components/TransferFormCard/TransferFormCard.js";

export function OperationsPage({ outlet }) {
    outlet.innerHTML = `
        <h1 class="page-title">Operations</h1>

        <section class="grid grid-2" style="margin-bottom:20px;">
            <div class="card">
                <h3>Deposit</h3>

                <form class="form" id="dep-form" novalidate>
                    <div id="dep-banner" class="banner"
                         role="status" aria-live="polite" hidden></div>

                    <div class="field">
                        <label for="dep-acc">Account</label>
                        <select id="dep-acc"></select>
                    </div>

                    <div class="field">
                        <label for="dep-amt">Amount</label>
                        <input id="dep-amt" type="number"
                               step="0.01" min="0.01"
                               placeholder="0.00">
                    </div>

                    <button class="btn" type="submit">Deposit</button>
                </form>
            </div>

            <div class="card">
                <h3>Withdraw</h3>

                <form class="form" id="wd-form" novalidate>
                    <div id="wd-banner" class="banner"
                         role="status" aria-live="polite" hidden></div>

                    <div class="field">
                        <label for="wd-acc">Account</label>
                        <select id="wd-acc"></select>
                    </div>

                    <div class="field">
                        <label for="wd-amt">Amount</label>
                        <input id="wd-amt" type="number"
                               step="0.01" min="0.01"
                               placeholder="0.00">
                    </div>

                    <button class="btn" type="submit">Withdraw</button>
                </form>
            </div>
        </section>

        <section class="card">
            <h3>Transfer</h3>
            <transfer-form-card id="transfer"></transfer-form-card>
        </section>
    `;

    const depBanner = outlet.querySelector("#dep-banner");
    const wdBanner = outlet.querySelector("#wd-banner");
    const card = outlet.querySelector("#transfer");

    const fillSelects = (accounts) => {
        const opts = accounts.map(a =>
            `<option value="${a.accountNumber}">
                ${a.accountType === "SAVINGS" ? "Savings" : "Current"}
                · ${a.accountNumber} · ${ui.money(a.balance)}
            </option>`
        ).join("");

        outlet.querySelector("#dep-acc").innerHTML = opts;
        outlet.querySelector("#wd-acc").innerHTML = opts;

        card.accounts = accounts;
    };

    const onDep = async (e) => {
        e.preventDefault();

        const acc = outlet.querySelector("#dep-acc").value;
        const rawAmt = outlet.querySelector("#dep-amt").value;
        const errMsg = forms.validateField("amount", rawAmt);

        if (errMsg) {
            return forms.showBanner(depBanner, "error", errMsg);
        }

        const amt = parseFloat(rawAmt);
        forms.showBanner(depBanner, "", "");

        try {
            await api.transactions.deposit(acc, amt);

            forms.showBanner(
                depBanner,
                "success",
                `Deposited ${ui.money(amt)} into ${acc}.`
            );

            outlet.querySelector("#dep-amt").value = "";

            fillSelects(await api.accounts.list());

        } catch (err) {
            forms.showBanner(
                depBanner,
                "error",
                forms.messageFor(err.code, err.message)
            );
        }
    };

    const onWd = async (e) => {
        e.preventDefault();

        const acc = outlet.querySelector("#wd-acc").value;
        const rawAmt = outlet.querySelector("#wd-amt").value;
        const errMsg = forms.validateField("amount", rawAmt);

        if (errMsg) {
            return forms.showBanner(wdBanner, "error", errMsg);
        }

        const amt = parseFloat(rawAmt);
        forms.showBanner(wdBanner, "", "");

        try {
            await api.transactions.withdraw(acc, amt);

            forms.showBanner(
                wdBanner,
                "success",
                `Withdrew ${ui.money(amt)} from ${acc}.`
            );

            outlet.querySelector("#wd-amt").value = "";

            fillSelects(await api.accounts.list());

        } catch (err) {
            forms.showBanner(
                wdBanner,
                "error",
                forms.messageFor(err.code, err.message)
            );
        }
    };

    const onTransferSuccess = async () => {
        fillSelects(await api.accounts.list());
    };

    outlet.querySelector("#dep-form")
        .addEventListener("submit", onDep);

    outlet.querySelector("#wd-form")
        .addEventListener("submit", onWd);

    card.addEventListener("transfer-success", onTransferSuccess);

    api.accounts.list()
        .then(fillSelects)
        .catch(err => {
            forms.showBanner(
                depBanner,
                "error",
                forms.messageFor(err.code, err.message)
            );
        });

    return () => {
        outlet.querySelector("#dep-form")
            ?.removeEventListener("submit", onDep);

        outlet.querySelector("#wd-form")
            ?.removeEventListener("submit", onWd);

        card.removeEventListener(
            "transfer-success",
            onTransferSuccess
        );
    };
}

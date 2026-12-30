
/*
  Component: KpiCard
  Props: label, value, delta, loading, currency
  Events: none
*/

const STYLE = `
:host {
    display: block;
}

.card {
    position: relative;
    background: var(--color-surface);
    border: 1px solid var(--color-line);
    border-radius: var(--radius-lg);
    padding: 18px 20px;
    box-shadow: var(--shadow-md);
    overflow: hidden;
    transition: transform 0.15s ease, box-shadow 0.15s ease;
}

.card::before {
    content: "";
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    height: 3px;
    background: linear-gradient(90deg, var(--accent, var(--color-primary)) 0%, #60a5fa 100%);
    opacity: 0.9;
}

.card:hover {
    transform: translateY(-2px);
    box-shadow: var(--shadow-lg);
}

.label {
    color: var(--color-muted);
    font-size: var(--text-xs);
    font-weight: 600;
    text-transform: uppercase;
    letter-spacing: .05em;
}

.value {
    font-size: 26px;
    font-weight: 700;
    letter-spacing: -0.02em;
    color: var(--color-ink);
    margin-top: 6px;
    font-variant-numeric: tabular-nums;
}

.sub {
    font-size: var(--text-xs);
    color: var(--color-muted);
    margin-top: 4px;
}

.delta {
    font-size: var(--text-xs);
    margin-top: 4px;
}

.delta.up {
    color: var(--color-success);
}

.delta.down {
    color: var(--color-danger);
}

.skeleton {
    height: 24px;
    width: 60%;
    border-radius: var(--radius-sm);
    margin-top: 6px;
    background: var(--skeleton-bg);
    background-size: 400% 100%;
    animation: shimmer 1.2s infinite;
}

@keyframes shimmer {
    0% {
        background-position: 100% 0;
    }
    100% {
        background-position: -100% 0;
    }
}
`;

class KpiCard extends HTMLElement {
    static observedAttributes = [
        "label",
        "value",
        "delta",
        "loading",
        "currency"
    ];

    constructor() {
        super();
        this.attachShadow({ mode: "open" });
    }

    set data({ label, value, delta, loading } = {}) {
        if (label !== undefined) {
            this.setAttribute("label", label);
        }

        if (value !== undefined) {
            this.setAttribute("value", value);
        }

        if (delta !== undefined) {
            this.setAttribute("delta", delta);
        }

        if (loading !== undefined) {
            this.toggleAttribute("loading", !!loading);
        }

        this.#render();
    }

    connectedCallback() {
        this.#render();
    }

    attributeChangedCallback() {
        if (this.isConnected) {
            this.#render();
        }
    }

    #fmt(value) {
        if (
            value === null ||
            value === undefined ||
            value === ""
        ) {
            return "—";
        }

        const number = Number(value);

        if (!isFinite(number)) {
            return String(value);
        }

        if (!this.hasAttribute("currency")) {
            return number.toLocaleString("en-US");
        }

        const currency = this.getAttribute("currency") || "$";

        return currency + number.toLocaleString("en-US", {
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        });
    }

    #render() {
        const label = this.getAttribute("label") || "";
        const value = this.getAttribute("value");
        const delta = this.getAttribute("delta");
        const loading = this.hasAttribute("loading");

        this.shadowRoot.innerHTML = `
            <style>${STYLE}</style>

            <div class="card">
                <div class="label">${label}</div>

                ${
                    loading
                    ? `<div class="skeleton"></div>`
                    : `<div class="value">${this.#fmt(value)}</div>`
                }

                ${
                    delta && !loading
                    ? `<div class="delta ${
                        Number(delta) >= 0 ? "up" : "down"
                    }">${delta}</div>`
                    : ""
                }
            </div>
        `;
    }
}

customElements.define("kpi-card", KpiCard);

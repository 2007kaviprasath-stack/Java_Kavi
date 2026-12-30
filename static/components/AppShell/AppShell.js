
/*
  AppShell
  Props: brand, navItems, activeRoute, userRole
  Events: navigate, logout
*/

const sheet = new CSSStyleSheet();

sheet.replaceSync(
    await (await fetch(
        new URL("./AppShell.css", import.meta.url)
    )).text()
);

const DEFAULT_NAV = [
    {
        route: "dashboard",
        label: "Dashboard",
        href: "dashboard.html"
    },
    {
        route: "account",
        label: "Accounts",
        href: "account.html"
    },
    {
        route: "transfer",
        label: "Transfer",
        href: "transfer.html"
    },
    {
        route: "reports",
        label: "Reports",
        href: "reports.html"
    }
];

class AppShell extends HTMLElement {

    static observedAttributes = [
        "brand",
        "active-route",
        "user-role"
    ];

    #items = DEFAULT_NAV;

    constructor() {
        super();

        this.attachShadow({ mode: "open" });
        this.shadowRoot.adoptedStyleSheets = [sheet];
    }

    set navItems(value) {
        this.#items =
            Array.isArray(value) && value.length
                ? value
                : DEFAULT_NAV;

        this.#render();
    }

    get navItems() {
        return this.#items;
    }

    set activeRoute(value) {
        this.setAttribute("active-route", value);
    }

    get activeRoute() {
        return this.getAttribute("active-route") || "";
    }

    connectedCallback() {
        this.shadowRoot.addEventListener(
            "click",
            this.#onClick
        );

        this.#render();
    }

    disconnectedCallback() {
        this.shadowRoot.removeEventListener(
            "click",
            this.#onClick
        );
    }

    attributeChangedCallback() {
        if (this.isConnected) {
            this.#render();
        }
    }

    #onClick(event) {

        const element = event.composedPath().find(
            item =>
                item instanceof HTMLElement &&
                item.matches("[data-action], [data-route]")
        );

        if (!element) return;

        if (element.dataset.action === "toggle") {
            this.toggleAttribute("drawer-open");
            this.#render();
            return;
        }

        if (element.dataset.action === "logout") {
            event.preventDefault();

            localStorage.removeItem("BANK_TOKEN");
            localStorage.removeItem("BANK_CUSTOMER");

            location.href = "index.html";
            return;
        }

        if (element.dataset.route) {
            event.preventDefault();

            const href = element.getAttribute("href");

            this.dispatchEvent(
                new CustomEvent("navigate", {
                    bubbles: true,
                    composed: true,
                    detail: {
                        route: element.dataset.route,
                        href
                    }
                })
            );

            location.href = href;
        }
    }

    #render() {

        const brand =
            this.getAttribute("brand") || "OOP Bank";

        const active = this.activeRoute;

        const role =
            this.getAttribute("user-role") || "CUSTOMER";

        const items = this.#items.filter(
            item => !item.roles || item.roles.includes(role)
        );

        const link = item =>
            `<a class="nav-link"
                href="${item.href}"
                data-route="${item.route}"
                ${item.route === active
                    ? 'aria-current="page"'
                    : ""}>
                ${item.label}
            </a>`;

        const navHtml = items.map(link).join("") +
            `<a class="nav-link logout"
                href="index.html"
                data-action="logout">
                Logout
            </a>`;

        this.shadowRoot.innerHTML = `
            <header class="header">
                <div class="bar">

                    <span class="brand">
                        <span class="brand-mark">O</span>
                        ${brand}
                    </span>

                    <nav class="nav" aria-label="Primary">
                        ${navHtml}
                    </nav>

                    <button
                        class="toggle"
                        data-action="toggle"
                        aria-expanded="${this.hasAttribute("drawer-open")}"
                        aria-controls="drawer">
                        ☰
                    </button>

                    <nav
                        class="drawer"
                        id="drawer"
                        aria-label="Mobile">
                        ${navHtml}
                    </nav>

                </div>
            </header>

            <slot></slot>
        `;
    }
}

customElements.define("app-shell", AppShell);

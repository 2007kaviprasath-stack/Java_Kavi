import { sessionStore } from "../auth/sessionStore.js";

const API_MODE =
    new URLSearchParams(location.search).get("mode") ||
    localStorage.getItem("API_MODE") ||
    "live";

const API_BASE =
    (location.protocol === "file:" || location.port === "5500" || location.port === "8000")
        ? "http://localhost:8081/api/v1"
        : "/api/v1";

/** List endpoints return either [...] (legacy/mock) or { content: [...] } (Phase 10 paged). */
function listItems(data) {
    if (Array.isArray(data)) return data;
    if (data && Array.isArray(data.content)) return data.content;
    return [];
}

export class ApiError extends Error {
    constructor(code, message, field = null, status = 0) {
        super(message);
        this.name = "ApiError";
        this.code = code;
        this.field = field;
        this.status = status;
    }
}

async function request(method, path, body, headers) {
    if (API_MODE === "mock") {
        throw new ApiError(
            "MOCK_MODE_DISABLED",
            "Mock mode is not configured in this API version."
        );
    }

    const token =
        typeof sessionStore.getToken === "function"
            ? sessionStore.getToken()
            : (sessionStore.get()?.token || null);
    const requestHeaders = {
        "Content-Type": "application/json",
        ...(token ? { "Authorization": "Bearer " + token } : {}),
        ...(headers || {})
    };

    let response;

    try {
        response = await fetch(API_BASE + path, {
            method,
            headers: requestHeaders,
            body: body ? JSON.stringify(body) : undefined
        });
    } catch {
        throw new ApiError(
            "NETWORK_ERROR",
            "Cannot reach the Spring Boot server. Check port 8090."
        );
    }

    let data = {};

    try {
        data = await response.json();
    } catch {
        // Response may have no JSON body (e.g., 204 No Content).
    }

    if (response.status === 401) {
        sessionStore.clear();
        throw new ApiError(
            "UNAUTHORIZED",
            "Invalid email or password.",
            null,
            401
        );
    }

    if (!response.ok) {
        throw new ApiError(
            data.code || "HTTP_" + response.status,
            data.message || response.statusText,
            data.field,
            response.status
        );
    }

    return data;
}

const api = {
    mode: API_MODE,
    ApiError,

    auth: {
        login: (email, password) =>
            request("POST", "/auth/login", {
                email,
                password
            })
    },

    accounts: {
        list: async () =>
            listItems(await request("GET", "/accounts")),

        listPaged: ({
            page = 0,
            size = 20,
            type = "",
            customerId = "",
            minBalance = "",
            search = "",
            sort = ""
        } = {}) => {
            const q = new URLSearchParams();
            q.set("page", page);
            q.set("size", size);
            if (type) q.set("type", type);
            if (customerId) q.set("customerId", customerId);
            if (minBalance !== "") q.set("minBalance", minBalance);
            if (search) q.set("search", search);
            if (sort) q.set("sort", sort);
            return request("GET", `/accounts?${q}`);
        },

        get: number =>
            request(
                "GET",
                `/accounts/${encodeURIComponent(number)}`
            ),

        transactions: async number =>
            listItems(
                await request(
                    "GET",
                    `/accounts/${encodeURIComponent(number)}/transactions`
                )
            ),

        applyInterest: number =>
            request(
                "POST",
                `/accounts/${encodeURIComponent(number)}/interest`,
                {}
            ),

        create: payload =>
            request("POST", "/accounts", payload),

        patch: (number, payload) =>
            request(
                "PATCH",
                `/accounts/${encodeURIComponent(number)}`,
                payload
            ),

        remove: number =>
            request(
                "DELETE",
                `/accounts/${encodeURIComponent(number)}`
            )
    },

    transactions: {
        deposit: (accountNumber, amount) =>
            request(
                "POST",
                "/transactions/deposit",
                { accountNumber, amount }
            ),

        withdraw: (accountNumber, amount) =>
            request(
                "POST",
                "/transactions/withdraw",
                { accountNumber, amount }
            ),

        transfer: (fromAccount, toAccount, amount, idempotencyKey) =>
            request(
                "POST",
                "/transactions/transfer",
                { fromAccount, toAccount, amount },
                idempotencyKey ? { "Idempotency-Key": idempotencyKey } : undefined
            )
    },

    reports: {
        highValue: threshold =>
            request(
                "GET",
                `/reports/high-value?threshold=${encodeURIComponent(threshold)}`
            ),

        totalsByType: () =>
            request("GET", "/reports/totals-by-type"),

        depositsByType: () =>
            request("GET", "/reports/deposits-by-type"),

        topTransactions: async limit =>
            listItems(
                await request(
                    "GET",
                    `/reports/top-transactions?limit=${limit || 5}`
                )
            )
    }
};

window.api = api;

export default api;

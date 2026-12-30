package com.example.bank;


import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

public class BankServer {

    private static BankService service;
    private static AccountRepository repository;

    public static void main(String[] args) throws Exception {

        repository = new JdbcAccountRepository();
        service = new BankService(repository);

        HttpServer server = HttpServer.create(
                new InetSocketAddress(8080), 0);

        server.createContext("/api", BankServer::handleRequest);
        server.setExecutor(null);
        server.start();

        System.out.println("================================");
        System.out.println(" OOP BANK API SERVER STARTED");
        System.out.println(" http://localhost:8080/api");
        System.out.println("================================");
    }

    private static void handleRequest(HttpExchange exchange)
            throws IOException {

        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath()
                .replaceFirst("^/api", "");

        Map<String, String> body = readBody(exchange);

        try {
            Object result = route(
                    method,
                    path,
                    body,
                    exchange.getRequestURI().getRawQuery()
            );

            sendResponse(exchange, 200, result);

        } catch (AccountNotFoundException e) {
            sendError(exchange, 404,
                    "ACCOUNT_NOT_FOUND", e.getMessage());

        } catch (InsufficientFundsException e) {
            sendError(exchange, 422,
                    "INSUFFICIENT_FUNDS", e.getMessage());

        } catch (Exception e) {
            e.printStackTrace();
            sendError(exchange, 400,
                    "REQUEST_ERROR", e.getMessage());
        }
    }

    private static Object route(
            String method,
            String path,
            Map<String, String> body,
            String query) throws Exception {

        // LOGIN
        if (method.equals("POST") && path.equals("/auth/login")) {

            String email = body.get("email");
            String password = body.get("password");

            if (!"alice123".equals(password)) {
                throw new Exception("Invalid email or password");
            }

            for (Account account : repository.findAll()) {
                Customer customer = account.getCustomer();

                if (customer.getEmail().equalsIgnoreCase(email)) {
                    return Map.of(
                            "token", "bank-token-" + customer.getId(),
                            "customer", Map.of(
                                    "id", customer.getId(),
                                    "name", customer.getName(),
                                    "email", customer.getEmail(),
                                    "role", "CUSTOMER"
                            )
                    );
                }
            }

            throw new Exception("Invalid email or password");
        }

        // LIST ACCOUNTS
        if (method.equals("GET") && path.equals("/accounts")) {
            return repository.findAll().stream()
                    .map(BankServer::accountJson)
                    .collect(Collectors.toList());
        }

        // ACCOUNT TRANSACTIONS
        if (method.equals("GET") &&
                path.matches("/accounts/[^/]+/transactions")) {

            String number = path.split("/")[2];
            Account account = repository.findByNumber(number);

            return account.getTransactions().stream()
                    .map(BankServer::transactionJson)
                    .collect(Collectors.toList());
        }

        // SINGLE ACCOUNT
        if (method.equals("GET") &&
                path.matches("/accounts/[^/]+")) {

            String number = path.substring("/accounts/".length());

            return accountJson(
                    repository.findByNumber(number)
            );
        }

        // DEPOSIT
        if (method.equals("POST") &&
                path.equals("/transactions/deposit")) {

            String number = body.get("accountNumber");
            double amount = Double.parseDouble(body.get("amount"));

            service.deposit(number, amount);

            Account account = repository.findByNumber(number);

            return Map.of(
                    "account", accountJson(account),
                    "transaction", lastTransaction(account)
            );
        }

        // WITHDRAW
        if (method.equals("POST") &&
                path.equals("/transactions/withdraw")) {

            String number = body.get("accountNumber");
            double amount = Double.parseDouble(body.get("amount"));

            service.withdraw(number, amount);

            Account account = repository.findByNumber(number);

            return Map.of(
                    "account", accountJson(account),
                    "transaction", lastTransaction(account)
            );
        }

        // TRANSFER
        if (method.equals("POST") &&
                path.equals("/transactions/transfer")) {

            String fromNumber = body.get("fromAccount");
            String toNumber = body.get("toAccount");
            double amount = Double.parseDouble(body.get("amount"));

            service.transfer(fromNumber, toNumber, amount);

            Account from = repository.findByNumber(fromNumber);
            Account to = repository.findByNumber(toNumber);

            return Map.of(
                    "from", accountJson(from),
                    "to", accountJson(to),
                    "txOut", lastTransaction(from),
                    "txIn", lastTransaction(to)
            );
        }

        // APPLY INTEREST
        if (method.equals("POST") &&
                path.matches("/accounts/[^/]+/interest")) {

            String number = path.split("/")[2];

            service.applyInterest(number);

            Account account = repository.findByNumber(number);
            Map<String, Object> transaction = lastTransaction(account);

            return Map.of(
                    "account", accountJson(account),
                    "interest", transaction.get("amount"),
                    "transaction", transaction
            );
        }

        // HIGH VALUE ACCOUNTS
        if (method.equals("GET") &&
                path.equals("/reports/high-value")) {

            double threshold = Double.parseDouble(
                    queryValue(query, "threshold", "0")
            );

            return repository.findAll().stream()
                    .filter(a -> a.getBalance() >= threshold)
                    .sorted(Comparator.comparingDouble(
                            Account::getBalance).reversed())
                    .map(BankServer::accountJson)
                    .collect(Collectors.toList());
        }

        // TOTAL BALANCE BY TYPE
        if (method.equals("GET") &&
                path.equals("/reports/totals-by-type")) {

            Map<String, Double> totals = new LinkedHashMap<>();

            for (Account account : repository.findAll()) {
                totals.merge(
                        account.getType().name(),
                        account.getBalance(),
                        Double::sum
                );
            }

            return totals;
        }

        // TOTAL DEPOSITS BY TYPE
        if (method.equals("GET") &&
                path.equals("/reports/deposits-by-type")) {

            Map<String, Double> totals = new LinkedHashMap<>();

            for (Account account : repository.findAll()) {

                double deposits = account.getTransactions().stream()
                        .filter(t ->
                                t.getType() == TransactionType.DEPOSIT)
                        .mapToDouble(Transaction::getAmount)
                        .sum();

                totals.merge(
                        account.getType().name(),
                        deposits,
                        Double::sum
                );
            }

            return totals;
        }

        // TOP TRANSACTIONS
        if (method.equals("GET") &&
                path.equals("/reports/top-transactions")) {

            int n = Integer.parseInt(
                    queryValue(query, "n", "5")
            );

            return repository.findAll().stream()
                    .flatMap(a -> a.getTransactions().stream())
                    .sorted(Comparator.comparingDouble(
                            Transaction::getAmount).reversed())
                    .limit(Math.max(0, n))
                    .map(BankServer::transactionJson)
                    .collect(Collectors.toList());
        }

        throw new Exception(
                "API route not found: " + method + " " + path
        );
    }

    // ACCOUNT JSON
    private static Map<String, Object> accountJson(Account account) {

        Customer customer = account.getCustomer();

        Map<String, Object> data = new LinkedHashMap<>();

        data.put("accountNumber", account.getAccountNumber());
        data.put("accountType", account.getType().name());
        data.put("balance", account.getBalance());
        data.put("customerId", customer.getId());
        data.put("customerName", customer.getName());
        data.put("customerEmail", customer.getEmail());

        if (account instanceof CurrentAccount) {
            data.put("overdraftLimit",
                    ((CurrentAccount) account).getOverdraftLimit());
        } else {
            data.put("overdraftLimit", 0);
        }

        return data;
    }

    // TRANSACTION JSON
    private static Map<String, Object> transactionJson(Transaction tx) {

        Map<String, Object> data = new LinkedHashMap<>();

        data.put("accountNumber", tx.getAccountNumber());
        data.put("type", tx.getType().name());
        data.put("amount", tx.getAmount());
        data.put("balanceAfter", tx.getBalanceAfter());
        data.put("description", tx.getDescription());
        data.put("createdAt", tx.getTimestamp().toString());

        return data;
    }

    private static Map<String, Object> lastTransaction(Account account) {

        List<Transaction> transactions = account.getTransactions();

        if (transactions.isEmpty()) {
            return new LinkedHashMap<>();
        }

        return transactionJson(
                transactions.get(transactions.size() - 1)
        );
    }

    // READ JSON REQUEST BODY
    private static Map<String, String> readBody(
            HttpExchange exchange) throws IOException {

        String raw = new String(
                exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8
        );

        Map<String, String> result = new HashMap<>();

        java.util.regex.Matcher matcher =
                java.util.regex.Pattern.compile(
                        "\"([^\"]+)\"\\s*:\\s*(\"((?:\\\\.|[^\"])*)\"|[^,}]+)"
                ).matcher(raw);

        while (matcher.find()) {

            String value = matcher.group(3) != null
                    ? matcher.group(3)
                    : matcher.group(2).trim();

            result.put(matcher.group(1), value);
        }

        return result;
    }

    private static String queryValue(
            String query,
            String key,
            String defaultValue) {

        if (query == null) return defaultValue;

        for (String item : query.split("&")) {

            String[] parts = item.split("=", 2);

            if (parts.length == 2 && parts[0].equals(key)) {
                return URLDecoder.decode(
                        parts[1],
                        StandardCharsets.UTF_8
                );
            }
        }

        return defaultValue;
    }

    // CORS
    private static void addCorsHeaders(HttpExchange exchange) {

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Origin", "*");

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Methods",
                "GET, POST, OPTIONS");

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Headers",
                "Content-Type, Idempotency-Key");
    }

    // SEND JSON RESPONSE
    private static void sendResponse(
            HttpExchange exchange,
            int status,
            Object data) throws IOException {

        byte[] response = Json.stringify(data)
                .getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type", "application/json; charset=UTF-8");

        exchange.sendResponseHeaders(status, response.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response);
        }
    }

    private static void sendError(
            HttpExchange exchange,
            int status,
            String code,
            String message) throws IOException {

        Map<String, Object> error = new LinkedHashMap<>();

        error.put("code", code);
        error.put("message",
                message == null ? "Request failed" : message);

        sendResponse(exchange, status, error);
    }
}


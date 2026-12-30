package com.example.bank;


public class Main {

    public static void main(String[] args) {

        // Dependency injection: wire layers together
        AccountRepository repository =
                new JdbcAccountRepository();

        BankService service = new BankService(repository);

        new BankUI(service).run();
    }
}


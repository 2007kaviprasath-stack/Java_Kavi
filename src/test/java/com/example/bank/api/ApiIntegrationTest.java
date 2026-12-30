package com.example.bank.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.concurrent.atomic.AtomicLong;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    private static final AtomicLong SEQ = new AtomicLong(1);

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private String login(String email, String pw) throws Exception {
        var res = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + pw + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return json.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    private String admin() throws Exception { return login("admin@bank.local", "admin123"); }
    private String teller() throws Exception { return login("teller@bank.local", "teller123"); }
    private String customer() throws Exception { return login("alice@mail.com", "alice123"); }

    private String uniqueId(String prefix) {
        return prefix + "-" + SEQ.incrementAndGet();
    }

    private String newSavings(String prefix, double initial) throws Exception {
        String id = uniqueId(prefix);
        String email = id.toLowerCase() + "@test.local";
        var body = """
                {
                  "customerId": "%s",
                  "customerName": "Test User",
                  "customerEmail": "%s",
                  "accountType": "SAVINGS",
                  "initialDeposit": %s,
                  "overdraftLimit": 0
                }
                """.formatted(id, email, initial);

        var res = mvc.perform(post("/api/v1/accounts")
                        .header("Authorization", "Bearer " + teller())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        return json.readTree(res.getResponse().getContentAsString()).get("accountNumber").asText();
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void loginWithValidSeededUser_returnsJwtAndCustomer() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@bank.local\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.customer.role").value("ADMIN"))
                .andExpect(jsonPath("$.customer.email").value("admin@bank.local"));
    }

    @Test
    void loginWithWrongPassword_returns401() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@bank.local\",\"password\":\"WRONG\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registerNewCustomer_returns201AndCustomerRole() throws Exception {
        String id = uniqueId("REG");
        var body = """
                {"id":"%s","name":"New User","email":"%s@test.local","password":"password123"}
                """.formatted(id, id.toLowerCase());

        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.customer.role").value("CUSTOMER"));
    }

    @Test
    void accountsEndpointRequiresAuth() throws Exception {
        mvc.perform(get("/api/v1/accounts"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void accountsEndpointWithBadToken_returns401() throws Exception {
        mvc.perform(get("/api/v1/accounts")
                        .header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerCanReadAccounts() throws Exception {
        mvc.perform(get("/api/v1/accounts")
                        .header("Authorization", "Bearer " + customer()))
                .andExpect(status().isOk());
    }

    @Test
    void customerCannotDeposit() throws Exception {
        var acc = newSavings("RBAC", 5000);
        mvc.perform(post("/api/v1/transactions/deposit")
                        .header("Authorization", "Bearer " + customer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountNumber\":\"" + acc + "\",\"amount\":100}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerCannotDeleteAccount() throws Exception {
        var acc = newSavings("DEL", 5000);
        mvc.perform(delete("/api/v1/accounts/" + acc)
                        .header("Authorization", "Bearer " + customer()))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerCannotViewReports() throws Exception {
        mvc.perform(get("/api/v1/reports/totals-by-type")
                        .header("Authorization", "Bearer " + customer()))
                .andExpect(status().isForbidden());
    }

    @Test
    void tellerCanDepositAndViewReports() throws Exception {
        var acc = newSavings("TEL", 5000);
        mvc.perform(post("/api/v1/transactions/deposit")
                        .header("Authorization", "Bearer " + teller())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountNumber\":\"" + acc + "\",\"amount\":100}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/reports/totals-by-type")
                        .header("Authorization", "Bearer " + teller()))
                .andExpect(status().isOk());
    }

    @Test
    void tellerCannotDeleteAccount() throws Exception {
        var acc = newSavings("TDEL", 5000);
        mvc.perform(delete("/api/v1/accounts/" + acc)
                        .header("Authorization", "Bearer " + teller()))
                .andExpect(status().isForbidden());
    }

    @Test
    void fullAccountLifecycle() throws Exception {
        var acc = newSavings("LIFE", 5000);

        mvc.perform(get("/api/v1/accounts/" + acc)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(acc))
                .andExpect(jsonPath("$.balance").value(5000.0));

        mvc.perform(get("/api/v1/accounts?page=0&size=5")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        mvc.perform(post("/api/v1/transactions/deposit")
                        .header("Authorization", "Bearer " + teller())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountNumber\":\"" + acc + "\",\"amount\":500}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(5500.0));

        mvc.perform(get("/api/v1/accounts/" + acc + "/transactions?page=0&size=10")
                        .header("Authorization", "Bearer " + customer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        mvc.perform(delete("/api/v1/accounts/" + acc)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void depositNegativeAmount_returns400() throws Exception {
        var acc = newSavings("NEG", 5000);
        mvc.perform(post("/api/v1/transactions/deposit")
                        .header("Authorization", "Bearer " + teller())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountNumber\":\"" + acc + "\",\"amount\":-5}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void savingsWithdrawBelowMin_returns422() throws Exception {
        var acc = newSavings("MIN", 5000);
        mvc.perform(post("/api/v1/transactions/withdraw")
                        .header("Authorization", "Bearer " + teller())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountNumber\":\"" + acc + "\",\"amount\":4500}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"));
    }

    @Test
    void transferToSameAccount_returns400() throws Exception {
        var acc = newSavings("SAME", 5000);
        mvc.perform(post("/api/v1/transactions/transfer")
                        .header("Authorization", "Bearer " + customer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccount\":\"" + acc + "\",\"toAccount\":\"" + acc + "\",\"amount\":100}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void transferWithIdempotencyKey_returnsSameResponseOnRetry() throws Exception {
        var from = newSavings("IDEM-A", 5000);
        var to = newSavings("IDEM-B", 3000);
        var key = "idem-test-" + SEQ.incrementAndGet();
        var body = "{\"fromAccount\":\"" + from + "\",\"toAccount\":\"" + to + "\",\"amount\":200}";

        mvc.perform(post("/api/v1/transactions/transfer")
                        .header("Authorization", "Bearer " + customer())
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/transactions/transfer")
                        .header("Authorization", "Bearer " + customer())
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/accounts/" + from)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(4800.0));
    }

    @Test
    void getMissingAccount_returns404() throws Exception {
        mvc.perform(get("/api/v1/accounts/DOES-NOT-EXIST")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_FOUND"));
    }
}

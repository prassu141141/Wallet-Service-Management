package com.example.wallet.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Full-stack tests: real security, real JWTs, real (in-memory) database. */
@SpringBootTest
@AutoConfigureMockMvc
class WalletFlowIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    private void register(String email) throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"password123\",\"fullName\":\"Test User\"}"))
                .andExpect(status().isCreated());
    }

    private String login(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("accessToken").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private void deposit(String token, String amount) throws Exception {
        mvc.perform(post("/api/wallets/me/deposit")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":" + amount + "}"))
                .andExpect(status().isOk());
    }

    @Test
    void registerLoginDeposit_updatesBalanceAndHistory() throws Exception {
        String email = uniqueEmail();
        register(email);
        String token = login(email);

        mvc.perform(get("/api/wallets/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0))
                .andExpect(jsonPath("$.currency").value("INR"));

        deposit(token, "100.50");
        deposit(token, "25.00");

        mvc.perform(get("/api/wallets/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(125.5));

        mvc.perform(get("/api/wallets/me/transactions").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("DEPOSIT"))
                .andExpect(jsonPath("$[0].amount").value(25.0))
                .andExpect(jsonPath("$[0].balanceAfter").value(125.5));
    }

    @Test
    void usersOnlySeeTheirOwnWallet() throws Exception {
        String emailA = uniqueEmail();
        String emailB = uniqueEmail();
        register(emailA);
        register(emailB);
        String tokenA = login(emailA);
        String tokenB = login(emailB);

        deposit(tokenA, "500.00");

        mvc.perform(get("/api/wallets/me").header("Authorization", bearer(tokenB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0));
    }

    @Test
    void walletEndpoints_withoutToken_return401() throws Exception {
        mvc.perform(get("/api/wallets/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void walletEndpoints_withGarbageToken_return401() throws Exception {
        mvc.perform(get("/api/wallets/me").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deposit_withNegativeAmount_returns400() throws Exception {
        String email = uniqueEmail();
        register(email);
        String token = login(email);

        mvc.perform(post("/api/wallets/me/deposit")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":-10}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").value("amount must be at least 0.01"));
    }

    @Test
    void deposit_withTooManyDecimals_returns400() throws Exception {
        String email = uniqueEmail();
        register(email);
        String token = login(email);

        mvc.perform(post("/api/wallets/me/deposit")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":10.555}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").value("amount can have at most 2 decimal places"));
    }

    @Test
    void register_withDuplicateEmail_returns409() throws Exception {
        String email = uniqueEmail();
        register(email);

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"password123\",\"fullName\":\"Again\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void register_withShortPassword_returns400() throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + uniqueEmail() + "\",\"password\":\"short\",\"fullName\":\"Test\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").value("password must be 8 to 72 characters"));
    }

    @Test
    void login_withWrongPassword_returns401() throws Exception {
        String email = uniqueEmail();
        register(email);

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    /**
     * The important one: many simultaneous deposits to the same wallet.
     * Some may be rejected with 409 (optimistic lock), but the final balance must always equal
     * exactly the deposits that were accepted. A lost update would break this.
     */
    @Test
    void concurrentDeposits_neverLoseAnUpdate() throws Exception {
        String email = uniqueEmail();
        register(email);
        String token = login(email);

        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return mvc.perform(post("/api/wallets/me/deposit")
                                .header("Authorization", bearer(token))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"amount\":10.00}"))
                        .andReturn().getResponse().getStatus();
            }));
        }
        start.countDown();

        int accepted = 0;
        for (Future<Integer> result : results) {
            if (result.get(30, TimeUnit.SECONDS) == 200) {
                accepted++;
            }
        }
        pool.shutdown();
        pool.awaitTermination(30, TimeUnit.SECONDS);

        assertTrue(accepted >= 1, "at least one deposit should succeed");

        String body = mvc.perform(get("/api/wallets/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        BigDecimal balance = json.get("balance").decimalValue();

        assertEquals(0, BigDecimal.valueOf(10L * accepted).compareTo(balance),
                "balance must equal the sum of accepted deposits, but was " + balance + " for " + accepted + " accepted");
    }
}

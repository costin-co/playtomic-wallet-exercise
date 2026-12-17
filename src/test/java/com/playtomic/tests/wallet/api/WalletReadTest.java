package com.playtomic.tests.wallet.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class WalletReadTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void returnsTheStoredWallet() throws Exception {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO wallets (id, balance) VALUES (?, ?)", id, new BigDecimal("25.17"));

        mvc.perform(get("/wallets/{id}", id))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"id":"%s","balance":25.17}
                        """.formatted(id), true));
    }

    @Test
    void returnsNotFoundForAnUnknownWallet() throws Exception {
        mvc.perform(get("/wallets/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsBadRequestForAnInvalidIdentifier() throws Exception {
        mvc.perform(get("/wallets/{id}", "invalid-id"))
                .andExpect(status().isBadRequest());
    }
}

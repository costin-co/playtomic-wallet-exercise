package com.playtomic.tests.wallet.api;

import com.playtomic.tests.wallet.service.Payment;
import com.playtomic.tests.wallet.service.StripeAmountTooSmallException;
import com.playtomic.tests.wallet.service.StripeService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.client.ResourceAccessException;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WalletTopUpTest {
    private static final String TEST_CARD = "4242 4242 4242 4242";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @MockBean
    private StripeService stripe;

    private UUID walletId;

    @BeforeEach
    void insertWallet() {
        walletId = UUID.randomUUID();
        jdbc.update("INSERT INTO wallets (id, balance) VALUES (?, ?)", walletId, new BigDecimal("25.17"));
    }

    @AfterEach
    void deleteWallet() {
        jdbc.update("DELETE FROM wallets WHERE id = ?", walletId);
    }

    @Test
    void creditsTheWalletAfterSuccessfulPayment() throws Exception {
        BigDecimal amount = new BigDecimal("15.25");
        when(stripe.charge(TEST_CARD, amount)).thenReturn(new Payment("payment-1"));

        topUp(walletId, TEST_CARD, "15.25").andExpect(status().isNoContent());

        verify(stripe).charge(TEST_CARD, amount);
        assertBalance("40.42");
    }

    @Test
    void doesNotChargeForAnUnknownWallet() throws Exception {
        topUp(UUID.randomUUID(), TEST_CARD, "15.25").andExpect(status().isNotFound());

        verifyNoInteractions(stripe);
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "0", "-1", "10.001", "100000000000000000.00"})
    void rejectsInvalidAmountsBeforeCharging(String amount) throws Exception {
        topUp(walletId, TEST_CARD, amount).andExpect(status().isBadRequest());

        verifyNoInteractions(stripe);
        assertBalance("25.17");
    }

    @Test
    void rejectsAnInvalidCardBeforeCharging() throws Exception {
        topUp(walletId, "not-a-card", "15.25").andExpect(status().isBadRequest());

        verifyNoInteractions(stripe);
        assertBalance("25.17");
    }

    @Test
    void leavesBalanceUnchangedWhenThePaymentIsRejected() throws Exception {
        when(stripe.charge(TEST_CARD, new BigDecimal("5.00")))
                .thenThrow(new StripeAmountTooSmallException());

        topUp(walletId, TEST_CARD, "5.00").andExpect(status().isUnprocessableEntity());

        assertBalance("25.17");
    }

    @Test
    void leavesBalanceUnchangedWhenThePaymentCannotBeConfirmed() throws Exception {
        when(stripe.charge(TEST_CARD, new BigDecimal("15.25")))
                .thenThrow(new ResourceAccessException("Payment request timed out"));

        topUp(walletId, TEST_CARD, "15.25").andExpect(status().isBadGateway());

        assertBalance("25.17");
    }

    @Test
    void creditsBothConcurrentTopUpsToTheSameWallet() throws Exception {
        CyclicBarrier bothPayments = new CyclicBarrier(2);
        when(stripe.charge(eq(TEST_CARD), any(BigDecimal.class))).thenAnswer(invocation -> {
            bothPayments.await(5, TimeUnit.SECONDS);
            return new Payment(UUID.randomUUID().toString());
        });

        ExecutorService requests = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> first = requests.submit(() ->
                    topUp(walletId, TEST_CARD, "10.10").andReturn().getResponse().getStatus());
            Future<Integer> second = requests.submit(() ->
                    topUp(walletId, TEST_CARD, "12.35").andReturn().getResponse().getStatus());

            assertThat(first.get(10, TimeUnit.SECONDS)).isEqualTo(204);
            assertThat(second.get(10, TimeUnit.SECONDS)).isEqualTo(204);
            assertBalance("47.62");
        } finally {
            requests.shutdownNow();
        }
    }

    private ResultActions topUp(UUID id, String cardNumber, String amount) throws Exception {
        return mvc.perform(post("/wallets/{id}/top-ups", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"creditCardNumber":"%s","amount":%s}
                        """.formatted(cardNumber, amount)));
    }

    private void assertBalance(String expected) {
        BigDecimal balance = jdbc.queryForObject("SELECT balance FROM wallets WHERE id = ?", BigDecimal.class, walletId);
        assertThat(balance).isEqualByComparingTo(expected);
    }
}

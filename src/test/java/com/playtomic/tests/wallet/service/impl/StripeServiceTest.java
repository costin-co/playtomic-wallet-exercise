package com.playtomic.tests.wallet.service.impl;


import com.playtomic.tests.wallet.service.Payment;
import com.playtomic.tests.wallet.service.StripeAmountTooSmallException;
import com.playtomic.tests.wallet.service.StripeService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.client.MockServerRestTemplateCustomizer;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

import java.math.BigDecimal;
import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * This test is failing with the current implementation.
 *
 * How would you test this?
 */
class StripeServiceTest {
private static final URI CHARGES_URI = URI.create("http://stripe.test/v1/stripe-simulator/charges");
private static final URI REFUNDS_URI = URI.create("http://stripe.test/v1/stripe-simulator/refunds");
private static final String TEST_CARD = "4242 4242 4242 4242";

private MockRestServiceServer server;
private StripeService stripe;

@BeforeEach
void setUp() {
    MockServerRestTemplateCustomizer mockServer = new MockServerRestTemplateCustomizer();
    stripe = new StripeService(CHARGES_URI, REFUNDS_URI,
            new RestTemplateBuilder().additionalCustomizers(mockServer));
    server = mockServer.getServer();
}

@Test
void mapsUnprocessableEntityToAmountTooSmall() {
    server.expect(requestTo(CHARGES_URI))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY));

    assertThrows(StripeAmountTooSmallException.class,
            () -> stripe.charge(TEST_CARD, new BigDecimal("5.00")));

    server.verify();
}

@Test
void sendsChargeRequestAndReadsPayment() throws Exception {
    String paymentId = "89492c4e-58e0-4b6a-9c52-c74b8f454cf8";
    server.expect(requestTo(CHARGES_URI))
            .andExpect(method(HttpMethod.POST))
            .andExpect(content().json("""
                        {"credit_card":"%s","amount":15.25}
                        """.formatted(TEST_CARD), true))
            .andRespond(withSuccess("""
                        {"id":"%s"}
                        """.formatted(paymentId), MediaType.APPLICATION_JSON));

    Payment payment = stripe.charge(TEST_CARD, new BigDecimal("15.25"));

    assertThat(payment).usingRecursiveComparison().isEqualTo(new Payment(paymentId));
    server.verify();
}
}

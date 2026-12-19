package com.playtomic.tests.wallet.service;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResponseErrorHandler;

@Component
public class StripeRestTemplateResponseErrorHandler implements ResponseErrorHandler {

    @Override
    public boolean hasError(ClientHttpResponse response) throws IOException {
        return response.getStatusCode().is5xxServerError() || response.getStatusCode().is4xxClientError();
    }

    @Override
    public void handleError(ClientHttpResponse response) throws IOException {
        if (response.getStatusCode().is5xxServerError()) {
            throw new StripeServiceException();
        }
        if (response.getStatusCode().is4xxClientError()) {
            if (response.getStatusCode().value() == HttpStatus.UNPROCESSABLE_ENTITY.value()) {
                throw new StripeAmountTooSmallException();
            }
            throw new StripeServiceException();
        }
    }
}

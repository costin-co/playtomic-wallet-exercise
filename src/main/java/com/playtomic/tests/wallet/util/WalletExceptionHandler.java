package com.playtomic.tests.wallet.util;

import com.playtomic.tests.wallet.api.WalletController;
import com.playtomic.tests.wallet.service.StripeAmountTooSmallException;
import com.playtomic.tests.wallet.service.StripeServiceException;
import com.playtomic.tests.wallet.service.WalletService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;

import java.io.IOException;

@RestControllerAdvice(assignableTypes = WalletController.class)
class WalletExceptionHandler {
    @ExceptionHandler(WalletService.WalletNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    void walletNotFound() {
    }

    @ExceptionHandler(WalletService.InvalidTopUpException.class)
    void invalidTopUp(WalletService.InvalidTopUpException exception, HttpServletResponse response) throws IOException {
        response.sendError(HttpStatus.BAD_REQUEST.value(), exception.getMessage());
    }

    @ExceptionHandler(StripeAmountTooSmallException.class)
    @ResponseStatus(code = HttpStatus.UNPROCESSABLE_ENTITY, reason = "Amount rejected by payment provider")
    void paymentRejected() {
    }

    @ExceptionHandler({StripeServiceException.class, RestClientException.class})
    @ResponseStatus(code = HttpStatus.BAD_GATEWAY, reason = "Payment could not be confirmed")
    void paymentNotConfirmed() {
    }
}

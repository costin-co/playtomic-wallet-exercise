package com.playtomic.tests.wallet.service;

import com.playtomic.tests.wallet.model.Wallet;
import com.playtomic.tests.wallet.repository.WalletRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class WalletService {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("99999999999999999.99");
    private static final Pattern CARD_NUMBER = Pattern.compile("[0-9]{12,19}");

    private final WalletRepository wallets;
    private final StripeService stripe;

    public WalletService(WalletRepository wallets, StripeService stripe) {
        this.wallets = wallets;
        this.stripe = stripe;
    }

    public WalletDetails getWallet(UUID id) {
        Wallet wallet = wallets.findById(id).orElseThrow(() -> new WalletNotFoundException(id));
        return new WalletDetails(wallet.getId(), wallet.getBalance());
    }

    public void topUp(UUID id, String creditCardNumber, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2 || amount.compareTo(MAX_AMOUNT) > 0) {
            throw new InvalidTopUpException("Invalid top-up amount");
        }
        if (creditCardNumber == null || !CARD_NUMBER.matcher(creditCardNumber.replace(" ", "")).matches()) {
            throw new InvalidTopUpException("Invalid card number");
        }
        if (!wallets.existsById(id)) {
            throw new WalletNotFoundException(id);
        }

        stripe.charge(creditCardNumber, amount);

        if (wallets.increaseBalance(id, amount) != 1) {
            throw new IllegalStateException("Payment succeeded but the wallet could not be credited: " + id);
        }
    }

    public record WalletDetails(UUID id, BigDecimal balance) {
    }

    public static class WalletNotFoundException extends RuntimeException {
        WalletNotFoundException(UUID id) {
            super("Wallet not found: " + id);
        }
    }

    public static class InvalidTopUpException extends RuntimeException {
        InvalidTopUpException(String message) {
            super(message);
        }
    }
}

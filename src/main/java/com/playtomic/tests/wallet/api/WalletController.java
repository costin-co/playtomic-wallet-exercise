package com.playtomic.tests.wallet.api;

import com.playtomic.tests.wallet.service.WalletService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
public class WalletController {
    private final Logger log = LoggerFactory.getLogger(WalletController.class);
    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping("/wallets/{id}")
    WalletService.WalletDetails getWallet(@PathVariable UUID id) {
        return walletService.getWallet(id);
    }

    @PostMapping("/wallets/{id}/top-ups")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void topUp(@PathVariable UUID id, @RequestBody TopUpRequest request) {
        walletService.topUp(id, request.creditCardNumber(), request.amount());
    }

    @RequestMapping("/")
    void log() {
        log.info("Logging from /");
    }

    record TopUpRequest(String creditCardNumber, BigDecimal amount) {
    }
}

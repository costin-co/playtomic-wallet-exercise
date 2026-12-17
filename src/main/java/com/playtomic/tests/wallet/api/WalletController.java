package com.playtomic.tests.wallet.api;

import com.playtomic.tests.wallet.repository.WalletRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
public class WalletController {
    private Logger log = LoggerFactory.getLogger(WalletController.class);
    private final WalletRepository wallets;

    public WalletController(WalletRepository wallets) {
        this.wallets = wallets;
    }

    @GetMapping("/wallets/{id}")
    ResponseEntity<WalletResponse> getWallet(@PathVariable UUID id) {
        return ResponseEntity.of(wallets.findById(id)
                .map(wallet -> new WalletResponse(wallet.getId(), wallet.getBalance())));
    }

    @RequestMapping("/")
    void log() {
        log.info("Logging from /");
    }

    record WalletResponse(UUID id, BigDecimal balance) {
    }
}

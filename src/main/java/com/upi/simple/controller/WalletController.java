package com.upi.simple.controller;

import com.upi.simple.dto.WalletResponse;
import com.upi.simple.entity.Wallet;
import com.upi.simple.service.WalletService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/wallets")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping("/me")
    public ResponseEntity<WalletResponse> myWallet(Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        Wallet wallet = walletService.getByUserId(userId);
        return ResponseEntity.ok(new WalletResponse(
                wallet.getId().toString(), wallet.getBalance(), wallet.getDailyLimit(),
                wallet.getSpentToday(), wallet.getStatus(),
                wallet.getOfflineQuota(), wallet.getOfflineSpent()));
    }

    @PostMapping("/me/replenish-quota")
    public ResponseEntity<WalletResponse> replenishQuota(
            @RequestParam(required = false) BigDecimal amount,
            Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        Wallet wallet = walletService.replenishOfflineQuota(userId, amount);
        return ResponseEntity.ok(new WalletResponse(
                wallet.getId().toString(), wallet.getBalance(), wallet.getDailyLimit(),
                wallet.getSpentToday(), wallet.getStatus(),
                wallet.getOfflineQuota(), wallet.getOfflineSpent()));
    }
}

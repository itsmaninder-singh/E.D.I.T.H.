package com.upi.api.controller;

import com.upi.api.dto.WalletResponse;
import com.upi.application.wallet.WalletService;
import com.upi.domain.wallet.Wallet;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/wallets")
@Tag(name = "Wallet", description = "Authenticated user's own wallet")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping("/me")
    public ResponseEntity<WalletResponse> myWallet(Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        Wallet wallet = walletService.getByUserId(userId);
        return ResponseEntity.ok(toResponse(wallet));
    }

    private WalletResponse toResponse(Wallet wallet) {
        return new WalletResponse(
                wallet.getId().toString(),
                wallet.getBalance().asBigDecimal(),
                wallet.getDailyLimit().asBigDecimal(),
                wallet.getSpentToday().asBigDecimal(),
                wallet.getStatus().name());
    }
}

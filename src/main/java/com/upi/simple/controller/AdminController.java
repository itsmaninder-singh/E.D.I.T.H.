package com.upi.simple.controller;

import com.upi.simple.dto.WalletResponse;
import com.upi.simple.entity.User;
import com.upi.simple.entity.Wallet;
import com.upi.simple.exception.UserNotFoundException;
import com.upi.simple.repository.UserRepository;
import com.upi.simple.service.WalletService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final WalletService walletService;
    private final UserRepository userRepository;

    public AdminController(WalletService walletService, UserRepository userRepository) {
        this.walletService = walletService;
        this.userRepository = userRepository;
    }

    @PostMapping("/users/{email}/freeze-wallet")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WalletResponse> freezeWallet(@PathVariable String email) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new UserNotFoundException(email));
        Wallet wallet = walletService.freeze(user.getId());
        return ResponseEntity.ok(toResponse(wallet));
    }

    @PostMapping("/users/{email}/unfreeze-wallet")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WalletResponse> unfreezeWallet(@PathVariable String email) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new UserNotFoundException(email));
        Wallet wallet = walletService.unfreeze(user.getId());
        return ResponseEntity.ok(toResponse(wallet));
    }

    private WalletResponse toResponse(Wallet wallet) {
        return new WalletResponse(wallet.getId().toString(), wallet.getBalance(),
                wallet.getDailyLimit(), wallet.getSpentToday(), wallet.getStatus());
    }
}

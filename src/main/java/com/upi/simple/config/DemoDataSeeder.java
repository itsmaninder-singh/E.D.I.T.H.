package com.upi.simple.config;

import com.upi.simple.entity.User;
import com.upi.simple.entity.Wallet;
import com.upi.simple.repository.UserRepository;
import com.upi.simple.repository.WalletRepository;
import com.upi.simple.service.UpiIdService;
import com.upi.simple.service.UserKeyPairService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final String DEMO_PASSWORD = "demo1234";

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final UpiIdService upiIdService;
    private final PasswordEncoder passwordEncoder;
    private final UserKeyPairService userKeyPairService;

    public DemoDataSeeder(UserRepository userRepository, WalletRepository walletRepository,
                          UpiIdService upiIdService, PasswordEncoder passwordEncoder,
                          UserKeyPairService userKeyPairService) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.upiIdService = upiIdService;
        this.passwordEncoder = passwordEncoder;
        this.userKeyPairService = userKeyPairService;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedIfMissing("alice@demo.com", "alice@demo", new BigDecimal("5000.00"), "USER");
        seedIfMissing("bob@demo.com", "bob@demo", new BigDecimal("1000.00"), "USER");
        seedIfMissing("carol@demo.com", "carol@demo", new BigDecimal("2500.00"), "USER");
        seedIfMissing("admin@demo.com", "admin@demo", new BigDecimal("0.00"), "ADMIN");
    }

    @Transactional
    void seedIfMissing(String email, String vpa, BigDecimal balance, String role) {
        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null) {
            user = new User();
            user.setEmail(email);
            user.setPasswordHash(passwordEncoder.encode(DEMO_PASSWORD));
            user.setRole(role);
            userRepository.save(user);

            Wallet wallet = new Wallet();
            wallet.setUserId(user.getId());
            wallet.setDailyLimit(new BigDecimal("2000.00"));
            wallet.setBalance(balance);
            wallet.setOpeningBalance(balance);
            wallet.setOfflineQuota(new BigDecimal("500.00"));
            walletRepository.save(wallet);

            upiIdService.register(user.getId(), vpa);
            log.info("Seeded demo account {} ({}) role={} balance={}", email, vpa, role, balance);
        } else if ("USER".equals(role)) {
            Wallet wallet = walletRepository.findByUserId(user.getId()).orElse(null);
            if (wallet != null && (wallet.getOfflineQuota() == null || wallet.getOfflineQuota().signum() == 0)) {
                wallet.setOfflineQuota(new BigDecimal("500.00"));
                walletRepository.save(wallet);
                log.info("Backfilled offline quota to 500.00 for demo account {}", email);
            }
        }

        boolean rotated = userKeyPairService.ensureDeviceKeyAvailable(user.getId()) != null;
        if (rotated) {
            log.info("Signing key (re)established for {} — keys are now persisted to database", email);
        }
    }
}

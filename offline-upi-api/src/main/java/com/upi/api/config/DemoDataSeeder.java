package com.upi.api.config;

import com.upi.application.auth.RegisterUserService;
import com.upi.application.upi.UpiIdService;
import com.upi.domain.common.Money;
import com.upi.domain.ports.out.UserRepositoryPort;
import com.upi.domain.ports.out.WalletRepositoryPort;
import com.upi.domain.user.User;
import com.upi.domain.wallet.Wallet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final String DEMO_PASSWORD = "demo1234";

    private final RegisterUserService registerUserService;
    private final UpiIdService upiIdService;
    private final UserRepositoryPort userRepository;
    private final WalletRepositoryPort walletRepository;

    public DemoDataSeeder(RegisterUserService registerUserService,
                          UpiIdService upiIdService,
                          UserRepositoryPort userRepository,
                          WalletRepositoryPort walletRepository) {
        this.registerUserService = registerUserService;
        this.upiIdService = upiIdService;
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedIfMissing("alice@demo.com", "alice@demo", new BigDecimal("5000.00"));
        seedIfMissing("bob@demo.com", "bob@demo", new BigDecimal("1000.00"));
        seedIfMissing("carol@demo.com", "carol@demo", new BigDecimal("2500.00"));
    }

    @Transactional
    void seedIfMissing(String email, String vpa, BigDecimal balance) {
        if (userRepository.existsByEmail(email)) {
            return;
        }

        User user = registerUserService.register(email, DEMO_PASSWORD);
        upiIdService.register(user.getId(), vpa);

        Wallet wallet = walletRepository.findByUserId(user.getId()).orElseThrow();
        wallet.credit(Money.of(balance));
        walletRepository.save(wallet);

        log.info("Seeded demo account {} ({}) with balance {}", email, vpa, balance);
    }
}

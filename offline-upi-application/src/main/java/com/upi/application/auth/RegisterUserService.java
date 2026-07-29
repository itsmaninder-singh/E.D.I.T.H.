package com.upi.application.auth;

import com.upi.application.auth.ports.PasswordHasherPort;
import com.upi.domain.common.Money;
import com.upi.domain.exception.DuplicateEmailException;
import com.upi.domain.ports.out.UserRepositoryPort;
import com.upi.domain.ports.out.WalletRepositoryPort;
import com.upi.domain.user.User;
import com.upi.domain.wallet.Wallet;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class RegisterUserService {

    private static final Money DEFAULT_DAILY_LIMIT = Money.of(new BigDecimal("2000.00"));

    private final UserRepositoryPort userRepository;
    private final WalletRepositoryPort walletRepository;
    private final PasswordHasherPort passwordHasher;

    public RegisterUserService(UserRepositoryPort userRepository,
                               WalletRepositoryPort walletRepository,
                               PasswordHasherPort passwordHasher) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.passwordHasher = passwordHasher;
    }

    @Transactional
    public User register(String email, String rawPassword) {
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }

        String hash = passwordHasher.hash(rawPassword);
        User user = User.register(email, hash);
        userRepository.save(user);

        Wallet wallet = Wallet.openFor(user.getId(), DEFAULT_DAILY_LIMIT);
        walletRepository.save(wallet);

        return user;
    }
}

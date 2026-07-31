package com.upi.simple.service;

import com.upi.simple.dto.AuthResponse;
import com.upi.simple.entity.User;
import com.upi.simple.entity.Wallet;
import com.upi.simple.exception.DuplicateEmailException;
import com.upi.simple.exception.InvalidCredentialsException;
import com.upi.simple.repository.UserRepository;
import com.upi.simple.repository.WalletRepository;
import com.upi.simple.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AuthService {

    private static final BigDecimal DEFAULT_DAILY_LIMIT = new BigDecimal("2000.00");

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository userRepository, WalletRepository walletRepository,
                       PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @Transactional
    public AuthResponse register(String email, String rawPassword) {
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        userRepository.save(user);

        Wallet wallet = new Wallet();
        wallet.setUserId(user.getId());
        wallet.setDailyLimit(DEFAULT_DAILY_LIMIT);
        walletRepository.save(wallet);

        String token = jwtUtil.generateAccessToken(user.getId(), user.getEmail());
        return new AuthResponse(token, user.getId().toString());
    }

    public AuthResponse login(String email, String rawPassword) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        String token = jwtUtil.generateAccessToken(user.getId(), user.getEmail());
        return new AuthResponse(token, user.getId().toString());
    }
}

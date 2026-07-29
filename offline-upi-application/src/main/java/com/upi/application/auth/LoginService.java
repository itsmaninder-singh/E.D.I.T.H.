package com.upi.application.auth;

import com.upi.application.auth.ports.PasswordHasherPort;
import com.upi.application.auth.ports.TokenProviderPort;
import com.upi.domain.exception.DomainException;
import com.upi.domain.ports.out.UserRepositoryPort;
import com.upi.domain.user.User;
import com.upi.domain.user.UserStatus;
import org.springframework.stereotype.Service;

@Service
public class LoginService {

    private final UserRepositoryPort userRepository;
    private final PasswordHasherPort passwordHasher;
    private final TokenProviderPort tokenProvider;

    public LoginService(UserRepositoryPort userRepository,
                        PasswordHasherPort passwordHasher,
                        TokenProviderPort tokenProvider) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.tokenProvider = tokenProvider;
    }

    public AuthResult login(String email, String rawPassword) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new);

        if (user.getStatus() == UserStatus.BLACKLISTED) {
            throw new AccountBlacklistedException();
        }

        if (!passwordHasher.matches(rawPassword, user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        String accessToken = tokenProvider.generateAccessToken(user.getId(), user.getEmail());
        String refreshToken = tokenProvider.generateRefreshToken(user.getId());
        return new AuthResult(accessToken, refreshToken, user.getId());
    }

    public record AuthResult(String accessToken, String refreshToken, java.util.UUID userId) {}

    public static class InvalidCredentialsException extends DomainException {
        public InvalidCredentialsException() { super("Invalid email or password"); }
    }

    public static class AccountBlacklistedException extends DomainException {
        public AccountBlacklistedException() { super("This account has been blacklisted"); }
    }
}

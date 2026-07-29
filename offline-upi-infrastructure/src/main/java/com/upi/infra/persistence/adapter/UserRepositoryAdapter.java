package com.upi.infra.persistence.adapter;

import com.upi.domain.ports.out.UserRepositoryPort;
import com.upi.domain.user.User;
import com.upi.domain.user.UserStatus;
import com.upi.infra.persistence.entity.UserJpaEntity;
import com.upi.infra.persistence.repository.UserJpaRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class UserRepositoryAdapter implements UserRepositoryPort {

    private final UserJpaRepository jpaRepository;

    public UserRepositoryAdapter(UserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public User save(User user) {
        UserJpaEntity entity = new UserJpaEntity(
                user.getId(), user.getEmail(), user.getPasswordHash(),
                user.getStatus().name(), user.getCreatedAt());
        jpaRepository.save(entity);
        return user;
    }

    @Override
    public Optional<User> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jpaRepository.findByEmail(email).map(this::toDomain);
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpaRepository.existsByEmail(email);
    }

    private User toDomain(UserJpaEntity e) {
        return User.reconstitute(e.getId(), e.getEmail(), e.getPasswordHash(),
                UserStatus.valueOf(e.getStatus()), e.getCreatedAt());
    }
}

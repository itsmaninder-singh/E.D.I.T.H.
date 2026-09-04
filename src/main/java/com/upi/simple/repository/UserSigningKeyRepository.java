package com.upi.simple.repository;

import com.upi.simple.entity.UserSigningKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserSigningKeyRepository extends JpaRepository<UserSigningKey, UUID> {
    Optional<UserSigningKey> findByUserId(UUID userId);
}

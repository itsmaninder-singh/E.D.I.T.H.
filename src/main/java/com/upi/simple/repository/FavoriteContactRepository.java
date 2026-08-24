package com.upi.simple.repository;

import com.upi.simple.entity.FavoriteContact;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FavoriteContactRepository extends JpaRepository<FavoriteContact, UUID> {
    List<FavoriteContact> findByUserIdOrderByCreatedAtDesc(UUID userId);
    Optional<FavoriteContact> findByIdAndUserId(UUID id, UUID userId);
    boolean existsByUserIdAndVpa(UUID userId, String vpa);
}

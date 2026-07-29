package com.upi.infra.persistence.adapter;

import com.upi.domain.ports.out.UpiIdRepositoryPort;
import com.upi.domain.upi.UpiId;
import com.upi.infra.persistence.entity.UpiIdJpaEntity;
import com.upi.infra.persistence.repository.UpiIdJpaRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class UpiIdRepositoryAdapter implements UpiIdRepositoryPort {

    private final UpiIdJpaRepository jpaRepository;

    public UpiIdRepositoryAdapter(UpiIdJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public UpiId save(UpiId upiId) {
        UpiIdJpaEntity entity = new UpiIdJpaEntity(
                upiId.getId(), upiId.getUserId(), upiId.getVpa(), upiId.isActive(), upiId.getCreatedAt());
        jpaRepository.save(entity);
        return upiId;
    }

    @Override
    public Optional<UpiId> findByVpa(String vpa) {
        return jpaRepository.findByVpa(vpa).map(this::toDomain);
    }

    @Override
    public Optional<UpiId> findFirstActiveByUserId(UUID userId) {
        return jpaRepository.findFirstByUserIdAndActiveTrue(userId).map(this::toDomain);
    }

    @Override
    public boolean existsByVpa(String vpa) {
        return jpaRepository.existsByVpa(vpa);
    }

    private UpiId toDomain(UpiIdJpaEntity e) {
        return UpiId.reconstitute(e.getId(), e.getUserId(), e.getVpa(), e.isActive(), e.getCreatedAt());
    }
}

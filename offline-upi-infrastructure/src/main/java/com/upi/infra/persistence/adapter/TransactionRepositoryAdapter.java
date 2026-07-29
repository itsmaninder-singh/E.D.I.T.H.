package com.upi.infra.persistence.adapter;

import com.upi.domain.common.Money;
import com.upi.domain.ports.out.TransactionRepositoryPort;
import com.upi.domain.transaction.Transaction;
import com.upi.domain.transaction.TransactionStatus;
import com.upi.infra.persistence.entity.TransactionJpaEntity;
import com.upi.infra.persistence.repository.TransactionJpaRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class TransactionRepositoryAdapter implements TransactionRepositoryPort {

    private final TransactionJpaRepository jpaRepository;

    public TransactionRepositoryAdapter(TransactionJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Transaction save(Transaction transaction) {
        TransactionJpaEntity entity = new TransactionJpaEntity(
                transaction.getId(), transaction.getIdempotencyKey(),
                transaction.getSenderWalletId(), transaction.getReceiverWalletId(),
                transaction.getAmount().asBigDecimal(), transaction.getStatus().name(),
                transaction.getFailureReason(), transaction.getCreatedAt(), transaction.getSettledAt());
        jpaRepository.save(entity);
        return transaction;
    }

    @Override
    public Optional<Transaction> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Transaction> findByIdempotencyKey(String idempotencyKey) {
        return jpaRepository.findByIdempotencyKey(idempotencyKey).map(this::toDomain);
    }

    private Transaction toDomain(TransactionJpaEntity e) {
        return Transaction.reconstitute(
                e.getId(), e.getIdempotencyKey(), e.getSenderWalletId(), e.getReceiverWalletId(),
                Money.of(e.getAmount()), TransactionStatus.valueOf(e.getStatus()),
                e.getFailureReason(), e.getCreatedAt(), e.getSettledAt());
    }
}

package com.upi.application.payment;

import com.upi.domain.exception.DomainException;
import com.upi.domain.ports.out.TransactionRepositoryPort;
import com.upi.domain.ports.out.WalletRepositoryPort;
import com.upi.domain.transaction.Transaction;
import com.upi.domain.wallet.Wallet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SettlementService {

    private static final Logger log = LoggerFactory.getLogger(SettlementService.class);

    private final WalletRepositoryPort walletRepository;
    private final TransactionRepositoryPort transactionRepository;

    public SettlementService(WalletRepositoryPort walletRepository,
                             TransactionRepositoryPort transactionRepository) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional(noRollbackFor = DomainException.class)
    public Transaction settle(Transaction transaction) {
        transaction.transitionTo(com.upi.domain.transaction.TransactionStatus.PROCESSING);

        Wallet sender = walletRepository.findById(transaction.getSenderWalletId())
                .orElseThrow(() -> new IllegalStateException(
                        "Sender wallet vanished mid-settlement: " + transaction.getSenderWalletId()));
        Wallet receiver = walletRepository.findById(transaction.getReceiverWalletId())
                .orElseThrow(() -> new IllegalStateException(
                        "Receiver wallet vanished mid-settlement: " + transaction.getReceiverWalletId()));

        try {
            sender.debit(transaction.getAmount());
            receiver.credit(transaction.getAmount());
        } catch (DomainException ex) {

            transaction.markFailed(ex.getMessage());
            transactionRepository.save(transaction);
            log.warn("Settlement failed for txn {}: {}", transaction.getId(), ex.getMessage());
            throw ex;
        }

        walletRepository.save(sender);
        walletRepository.save(receiver);
        transaction.transitionTo(com.upi.domain.transaction.TransactionStatus.COMPLETED);
        Transaction saved = transactionRepository.save(transaction);

        log.info("SETTLED {} from wallet {} to wallet {} (txn={})",
                transaction.getAmount(), sender.getId(), receiver.getId(), transaction.getId());
        return saved;
    }
}

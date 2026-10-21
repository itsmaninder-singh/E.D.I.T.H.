package com.upi.simple.service;

import com.upi.simple.entity.Transaction;
import com.upi.simple.entity.Wallet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void notifyPaymentSettled(Transaction transaction, Wallet senderWallet, Wallet receiverWallet) {
        log.info("NOTIFY: payment {} settled — {} moved {} -> {}",
                transaction.getId(), transaction.getAmount(), senderWallet.getId(), receiverWallet.getId());

        pushBalanceUpdate(senderWallet.getId().toString(), senderWallet.getBalance(), "DEBIT", transaction.getId().toString());
        pushBalanceUpdate(receiverWallet.getId().toString(), receiverWallet.getBalance(), "CREDIT", transaction.getId().toString());
    }

    public void notifyPaymentFailed(Transaction transaction, String reason) {
        log.info("NOTIFY: payment attempt failed — amount {} reason '{}'", transaction.getAmount(), reason);
    }

    public void notifyWalletFrozen(String walletId, boolean frozen) {
        log.info("NOTIFY: wallet {} is now {}", walletId, frozen ? "FROZEN" : "ACTIVE");
        messagingTemplate.convertAndSend("/topic/wallet/" + walletId,
                Map.of("event", frozen ? "WALLET_FROZEN" : "WALLET_UNFROZEN", "walletId", walletId));
    }

    public void notifyBalanceUpdated(Wallet wallet) {
        pushBalanceUpdate(wallet.getId().toString(), wallet.getBalance(), "UPDATE", "REPLENISH");
    }

    private void pushBalanceUpdate(String walletId, BigDecimal newBalance, String direction, String transactionId) {
        messagingTemplate.convertAndSend("/topic/wallet/" + walletId, Map.of(
                "event", "BALANCE_UPDATED",
                "walletId", walletId,
                "balance", newBalance,
                "direction", direction,
                "transactionId", transactionId
        ));
    }
}

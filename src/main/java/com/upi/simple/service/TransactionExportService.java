package com.upi.simple.service;

import com.upi.simple.entity.Transaction;
import com.upi.simple.entity.Wallet;
import com.upi.simple.exception.WalletNotFoundException;
import com.upi.simple.repository.TransactionRepository;
import com.upi.simple.repository.WalletRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class TransactionExportService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    public TransactionExportService(WalletRepository walletRepository, TransactionRepository transactionRepository) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
    }

    public String exportCsv(UUID userId) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new WalletNotFoundException(userId.toString()));

        List<Transaction> transactions = transactionRepository.findAllForWallet(wallet.getId());

        StringBuilder csv = new StringBuilder();
        csv.append("transactionId,direction,amount,status,failureReason,createdAt,settledAt\n");

        for (Transaction t : transactions) {
            String direction = t.getSenderWalletId().equals(wallet.getId()) ? "DEBIT" : "CREDIT";
            csv.append(t.getId()).append(',')
               .append(direction).append(',')
               .append(t.getAmount()).append(',')
               .append(t.getStatus()).append(',')
               .append(t.getFailureReason() == null ? "" : t.getFailureReason().replace(",", ";")).append(',')
               .append(t.getCreatedAt()).append(',')
               .append(t.getSettledAt() == null ? "" : t.getSettledAt())
               .append('\n');
        }

        return csv.toString();
    }
}

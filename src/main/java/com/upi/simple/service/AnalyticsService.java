package com.upi.simple.service;

import com.upi.simple.dto.*;
import com.upi.simple.repository.TransactionRepository;
import com.upi.simple.state.TransactionState;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class AnalyticsService {

    private final TransactionRepository transactionRepository;

    public AnalyticsService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public List<DailyVolumeResponse> dailyVolume(int days) {
        Instant since = Instant.now().minusSeconds(days * 86400L);
        return transactionRepository.dailyVolumeRaw(since).stream()
                .map(row -> new DailyVolumeResponse(
                        String.valueOf(row[0]),
                        ((Number) row[1]).longValue(),
                        (BigDecimal) row[2]))
                .toList();
    }

    public List<TopUserResponse> topUsers(int limit) {
        return transactionRepository.topSendersRaw(limit).stream()
                .map(row -> new TopUserResponse((String) row[1], (BigDecimal) row[2]))
                .toList();
    }

    public SuccessRateResponse successRate() {
        long completed = transactionRepository.countByStatus(TransactionState.SUCCESS);
        long failed = transactionRepository.countByStatus(TransactionState.FAILED);
        long total = completed + failed;
        double rate = total == 0 ? 0.0 : (completed * 100.0) / total;
        return new SuccessRateResponse(completed, failed, Math.round(rate * 100.0) / 100.0);
    }

    public AveragePaymentResponse averagePayment() {
        return new AveragePaymentResponse(transactionRepository.averageAmountForStatus(TransactionState.SUCCESS));
    }

    public PeakHourResponse peakHour() {
        List<Object[]> rows = transactionRepository.peakHourRaw();
        if (rows.isEmpty()) {
            return new PeakHourResponse(-1, 0);
        }
        Object[] row = rows.get(0);
        return new PeakHourResponse(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
    }
}

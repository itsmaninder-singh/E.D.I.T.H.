package com.upi.simple.config;

import com.upi.simple.service.ReconciliationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReconciliationScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationScheduler.class);

    private final ReconciliationService reconciliationService;

    public ReconciliationScheduler(ReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @Scheduled(cron = "${upi.reconciliation.cron:0 0 2 * * *}")
    public void runNightlyReconciliation() {
        log.info("Starting scheduled reconciliation run");
        reconciliationService.reconcileAll();
    }
}

package com.upi.simple.controller;

import com.upi.simple.dto.*;
import com.upi.simple.service.AnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/analytics")
@PreAuthorize("hasRole('ADMIN')")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/daily-volume")
    public ResponseEntity<List<DailyVolumeResponse>> dailyVolume(@RequestParam(defaultValue = "7") int days) {
        return ResponseEntity.ok(analyticsService.dailyVolume(days));
    }

    @GetMapping("/top-users")
    public ResponseEntity<List<TopUserResponse>> topUsers(@RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(analyticsService.topUsers(limit));
    }

    @GetMapping("/success-rate")
    public ResponseEntity<SuccessRateResponse> successRate() {
        return ResponseEntity.ok(analyticsService.successRate());
    }

    @GetMapping("/average-payment")
    public ResponseEntity<AveragePaymentResponse> averagePayment() {
        return ResponseEntity.ok(analyticsService.averagePayment());
    }

    @GetMapping("/peak-hour")
    public ResponseEntity<PeakHourResponse> peakHour() {
        return ResponseEntity.ok(analyticsService.peakHour());
    }
}

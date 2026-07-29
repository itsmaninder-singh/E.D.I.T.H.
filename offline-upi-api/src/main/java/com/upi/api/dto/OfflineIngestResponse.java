package com.upi.api.dto;

public record OfflineIngestResponse(String outcome, String packetHash, String reason, String transactionId) {}

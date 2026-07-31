package com.upi.simple.dto;

public record OfflineIngestResponse(String outcome, String packetHash, String reason, String transactionId) {}

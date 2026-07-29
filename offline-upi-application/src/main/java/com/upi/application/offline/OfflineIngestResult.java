package com.upi.application.offline;

import java.util.UUID;

public record OfflineIngestResult(String outcome, String packetHash, String reason, UUID transactionId) {

    public static OfflineIngestResult settled(String hash, UUID transactionId) {
        return new OfflineIngestResult("SETTLED", hash, null, transactionId);
    }
    public static OfflineIngestResult duplicate(String hash) {
        return new OfflineIngestResult("DUPLICATE_DROPPED", hash, null, null);
    }
    public static OfflineIngestResult invalid(String hash, String reason) {
        return new OfflineIngestResult("INVALID", hash, reason, null);
    }
    public static OfflineIngestResult rejected(String hash, String reason) {
        return new OfflineIngestResult("REJECTED", hash, reason, null);
    }
}

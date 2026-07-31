package com.upi.simple.service;

public class OfflineIngestResult {
    public String outcome;
    public String packetHash;
    public String reason;
    public String transactionId;

    public static OfflineIngestResult settled(String hash, String txnId) {
        OfflineIngestResult r = new OfflineIngestResult();
        r.outcome = "SETTLED"; r.packetHash = hash; r.transactionId = txnId;
        return r;
    }
    public static OfflineIngestResult duplicate(String hash) {
        OfflineIngestResult r = new OfflineIngestResult();
        r.outcome = "DUPLICATE_DROPPED"; r.packetHash = hash;
        return r;
    }
    public static OfflineIngestResult invalid(String hash, String reason) {
        OfflineIngestResult r = new OfflineIngestResult();
        r.outcome = "INVALID"; r.packetHash = hash; r.reason = reason;
        return r;
    }
    public static OfflineIngestResult rejected(String hash, String reason) {
        OfflineIngestResult r = new OfflineIngestResult();
        r.outcome = "REJECTED"; r.packetHash = hash; r.reason = reason;
        return r;
    }
}

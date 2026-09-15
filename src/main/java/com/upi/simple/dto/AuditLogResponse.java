package com.upi.simple.dto;

import java.time.Instant;

public record AuditLogResponse(
        String id, String actorId, String action, String entityType, String entityId,
        String deviceId, String metadata, Instant occurredAt
) {}

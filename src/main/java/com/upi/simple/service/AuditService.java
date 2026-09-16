package com.upi.simple.service;

import com.upi.simple.entity.AuditLog;
import com.upi.simple.repository.AuditLogRepository;
import com.upi.simple.security.DeviceContext;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void record(UUID actorId, String action, String entityType, String entityId, String metadata) {
        AuditLog log = new AuditLog();
        log.setActorId(actorId);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDeviceId(DeviceContext.get());
        log.setMetadata(metadata);
        auditLogRepository.save(log);
    }
}

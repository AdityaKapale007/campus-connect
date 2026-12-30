package com.campusconnect.service;

import com.campusconnect.entity.AuditLog;
import com.campusconnect.repository.AuditLogRepository;
import com.campusconnect.security.CustomUserDetails;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void log(String action, String entityType, Object entityId, String details) {
        AuditLog entry = new AuditLog();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails cud) {
            entry.setActorId(cud.getId());
            entry.setActorEmail(cud.getEmail());
        }
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId == null ? null : String.valueOf(entityId));
        entry.setDetails(details != null && details.length() > 990 ? details.substring(0, 990) : details);
        auditLogRepository.save(entry);
    }
}

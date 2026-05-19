package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.domain.entity.AuditLog;
import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.enumerate.AuditAction;
import com.luxeStay.utp.domain.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementación del servicio de auditoría.
 * Ejecuta en una transacción independiente (REQUIRES_NEW) para garantizar que
 * el registro de auditoría se persiste incluso si la transacción principal falla.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void audit(AuditAction action,
                      String entityName,
                      Long entityId,
                      User user,
                      String ipAddress,
                      String userAgent) {
        try {
            AuditLog entry = AuditLog.builder()
                    .action(action)
                    .entityName(entityName)
                    .entityId(entityId)
                    .user(user)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .build();
            auditLogRepository.save(entry);

            log.debug("Audit [{}] entity={} id={} user={}",
                    action.name(),
                    entityName,
                    entityId,
                    user != null ? user.getEmail() : "anonymous");

        } catch (Exception ex) {
            log.warn("No se pudo guardar audit log [action={}, entity={}, id={}]: {}",
                    action, entityName, entityId, ex.getMessage());
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void audit(AuditAction action, String entityName, Long entityId, User user) {
        audit(action, entityName, entityId, user, null, null);
    }
}

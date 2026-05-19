package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.enumerate.AuditAction;

/**
 * Servicio para registrar entradas en la tabla audit_logs.
 * Cumple con OWASP A09 (Security Logging and Monitoring Failures).
 * Se invoca desde AuthServiceImpl, BookingServiceImpl y otros servicios críticos.
 */
public interface AuditLogService {

    /**
     * Registra una acción con contexto completo de red.
     *
     * @param action      tipo de acción auditada
     * @param entityName  nombre de la entidad afectada (p.ej. "User", "Booking")
     * @param entityId    ID de la entidad afectada (nullable)
     * @param user        usuario que ejecutó la acción (nullable para anónimos)
     * @param ipAddress   IP del cliente (nullable)
     * @param userAgent   User-Agent del cliente (nullable)
     */
    void audit(AuditAction action,
               String entityName,
               Long entityId,
               User user,
               String ipAddress,
               String userAgent);

    /**
     * Sobrecarga sin contexto de red (acciones internas del servidor).
     */
    void audit(AuditAction action, String entityName, Long entityId, User user);
}

package com.luxeStay.utp.infrastructure.controller;

import com.luxeStay.utp.domain.entity.Notification;
import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.repository.NotificationRepository;
import com.luxeStay.utp.domain.repository.UserRepository;
import com.luxeStay.utp.infrastructure.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * Notificaciones in-app del usuario autenticado.
 */
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationRepository notificationRepository;
    private final UserRepository         userRepository;

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    /** GET /notifications → { unread, items: [últimas 20] } */
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> list() {
        User user = currentUser();
        List<NotificationDto> items = notificationRepository
                .findTop20ByUserIdOrderByCreatedAtDesc(user.getId())
                .stream().map(NotificationDto::from).toList();
        return ResponseEntity.ok(Map.of(
                "unread", notificationRepository.countByUserIdAndReadFalse(user.getId()),
                "items",  items));
    }

    /** PATCH /notifications/{id}/read — marca una como leída. */
    @PatchMapping("/{id}/read")
    @Transactional
    public ResponseEntity<Void> markRead(@PathVariable Long id) {
        User user = currentUser();
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notificación", id));
        if (!n.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("No autorizado");
        }
        n.setRead(true);
        n.setReadAt(OffsetDateTime.now());
        notificationRepository.save(n);
        return ResponseEntity.noContent().build();
    }

    /** PATCH /notifications/read-all — marca todas como leídas. */
    @PatchMapping("/read-all")
    @Transactional
    public ResponseEntity<Void> markAllRead() {
        User user = currentUser();
        List<Notification> unread = notificationRepository.findByUserIdAndReadFalse(user.getId());
        OffsetDateTime now = OffsetDateTime.now();
        unread.forEach(n -> { n.setRead(true); n.setReadAt(now); });
        notificationRepository.saveAll(unread);
        return ResponseEntity.noContent().build();
    }

    record NotificationDto(Long id, String type, String title, String message,
                           Long referenceId, boolean read, String createdAt) {
        static NotificationDto from(Notification n) {
            return new NotificationDto(
                    n.getId(), n.getType().name(), n.getTitle(), n.getMessage(),
                    n.getReferenceId(), n.isRead(),
                    n.getCreatedAt() != null ? n.getCreatedAt().toString() : null);
        }
    }
}

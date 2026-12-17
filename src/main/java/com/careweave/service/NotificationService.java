package com.careweave.service;

import com.careweave.dto.NotificationPayload;
import com.careweave.entity.Family;
import com.careweave.entity.FamilyMember;
import com.careweave.entity.Notification;
import com.careweave.entity.User;
import com.careweave.entity.enums.NotificationSeverity;
import com.careweave.entity.enums.NotificationType;
import com.careweave.entity.enums.Role;
import com.careweave.exception.ResourceNotFoundException;
import com.careweave.repository.FamilyMemberRepository;
import com.careweave.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final FamilyMemberRepository familyMemberRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional
    public Notification notifyUser(Family family,
                                   User recipient,
                                   NotificationType type,
                                   String title,
                                   String message,
                                   NotificationSeverity severity,
                                   String referenceType,
                                   Long referenceId) {
        Notification notification = Notification.builder()
                .family(family)
                .recipient(recipient)
                .type(type)
                .title(title)
                .message(message)
                .severity(severity)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .read(false)
                .build();
        Notification saved = notificationRepository.save(notification);

        NotificationPayload payload = toPayload(saved, "NOTIFICATION");
        try {
            messagingTemplate.convertAndSendToUser(
                    recipient.getEmail(),
                    "/queue/notifications",
                    payload
            );
        } catch (Exception ex) {
            log.debug("WebSocket user push skipped: {}", ex.getMessage());
        }
        return saved;
    }

    @Transactional
    public void notifyAllCaregivers(Family family,
                                    User excludeUser,
                                    NotificationType type,
                                    String title,
                                    String message,
                                    NotificationSeverity severity,
                                    String referenceType,
                                    Long referenceId) {
        List<FamilyMember> caregivers = familyMemberRepository.findActiveCaregivers(
                family.getId(), List.of(Role.FAMILY_ADMIN, Role.FAMILY_MEMBER));
        for (FamilyMember member : caregivers) {
            if (excludeUser != null && member.getUser().getId().equals(excludeUser.getId())) {
                continue;
            }
            notifyUser(family, member.getUser(), type, title, message, severity, referenceType, referenceId);
        }
        broadcastFamilyEvent(family.getId(), type, title, message, severity, referenceType, referenceId, "NOTIFICATION");
    }

    public void broadcastFamilyEvent(Long familyId,
                                     NotificationType type,
                                     String title,
                                     String message,
                                     NotificationSeverity severity,
                                     String referenceType,
                                     Long referenceId,
                                     String eventType) {
        NotificationPayload payload = NotificationPayload.builder()
                .familyId(familyId)
                .type(type)
                .title(title)
                .message(message)
                .severity(severity)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .createdAt(LocalDateTime.now())
                .eventType(eventType)
                .build();
        try {
            messagingTemplate.convertAndSend("/topic/family/" + familyId + "/events", payload);
        } catch (Exception ex) {
            log.debug("WebSocket family broadcast skipped: {}", ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<Notification> getAllForUser(Long familyId, Long userId) {
        return notificationRepository.findByFamilyIdAndRecipientIdOrderByCreatedAtDesc(familyId, userId);
    }

    @Transactional(readOnly = true)
    public List<Notification> getRecentForUser(Long familyId, Long userId) {
        return notificationRepository.findTop30ByFamilyIdAndRecipientIdOrderByCreatedAtDesc(familyId, userId);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long familyId, Long userId) {
        return notificationRepository.countByFamilyIdAndRecipientIdAndReadFalse(familyId, userId);
    }

    @Transactional
    public void markAsRead(Long familyId, Long userId, Long notificationId) {
        Notification notification = notificationRepository
                .findByIdAndFamilyIdAndRecipientId(notificationId, familyId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());
            notificationRepository.save(notification);
        }
    }

    @Transactional
    public int markAllRead(Long familyId, Long userId) {
        return notificationRepository.markAllRead(familyId, userId, LocalDateTime.now());
    }

    private NotificationPayload toPayload(Notification n, String eventType) {
        return NotificationPayload.builder()
                .id(n.getId())
                .familyId(n.getFamily().getId())
                .type(n.getType())
                .title(n.getTitle())
                .message(n.getMessage())
                .severity(n.getSeverity())
                .referenceType(n.getReferenceType())
                .referenceId(n.getReferenceId())
                .createdAt(n.getCreatedAt())
                .eventType(eventType)
                .build();
    }
}

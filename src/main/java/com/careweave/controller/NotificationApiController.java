package com.careweave.controller;

import com.careweave.entity.FamilyMember;
import com.careweave.entity.Notification;
import com.careweave.security.WorkspaceSecurityService;
import com.careweave.service.NotificationService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationApiController {

    private final WorkspaceSecurityService securityService;
    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<?> recent(HttpSession session) {
        FamilyMember membership = securityService.getCurrentMembership(session);
        Long familyId = membership.getFamily().getId();
        Long userId = membership.getUser().getId();
        List<Notification> recent = notificationService.getRecentForUser(familyId, userId);
        long unread = notificationService.getUnreadCount(familyId, userId);
        var items = recent.stream().map(n -> Map.<String, Object>of(
                "id", n.getId(),
                "title", n.getTitle(),
                "message", n.getMessage(),
                "severity", n.getSeverity().name(),
                "read", n.isRead(),
                "createdAt", n.getCreatedAt().toString()
        )).toList();
        return ResponseEntity.ok(Map.of("unreadCount", unread, "items", items));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<?> markRead(@PathVariable Long id, HttpSession session) {
        FamilyMember membership = securityService.getCurrentMembership(session);
        notificationService.markAsRead(membership.getFamily().getId(), membership.getUser().getId(), id);
        long unread = notificationService.getUnreadCount(membership.getFamily().getId(), membership.getUser().getId());
        return ResponseEntity.ok(Map.of("unreadCount", unread));
    }

    @PostMapping("/read-all")
    public ResponseEntity<?> markAllRead(HttpSession session) {
        FamilyMember membership = securityService.getCurrentMembership(session);
        notificationService.markAllRead(membership.getFamily().getId(), membership.getUser().getId());
        return ResponseEntity.ok(Map.of("unreadCount", 0));
    }
}

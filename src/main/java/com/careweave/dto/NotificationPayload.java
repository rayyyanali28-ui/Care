package com.careweave.dto;

import com.careweave.entity.enums.NotificationSeverity;
import com.careweave.entity.enums.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationPayload {
    private Long id;
    private Long familyId;
    private NotificationType type;
    private String title;
    private String message;
    private NotificationSeverity severity;
    private String referenceType;
    private Long referenceId;
    private LocalDateTime createdAt;
    private String eventType; // NOTIFICATION, TASK_UPDATED, REQUEST_UPDATED, AVAILABILITY_UPDATED
}

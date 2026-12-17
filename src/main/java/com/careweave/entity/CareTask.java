package com.careweave.entity;

import com.careweave.entity.enums.TaskCategory;
import com.careweave.entity.enums.TaskPriority;
import com.careweave.entity.enums.TaskStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "care_tasks",
        indexes = {
                @Index(name = "idx_tasks_family_date", columnList = "family_id, scheduled_date"),
                @Index(name = "idx_tasks_family_status", columnList = "family_id, status"),
                @Index(name = "idx_tasks_assigned", columnList = "assigned_caregiver_id"),
                @Index(name = "idx_tasks_patient", columnList = "patient_id")
        })
public class CareTask extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "family_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_tasks_family"))
    private Family family;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_tasks_patient"))
    private Patient patient;

    @Column(name = "title", nullable = false, length = 180)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 40)
    private TaskCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private TaskPriority priority;

    @Builder.Default
    @Column(name = "critical_task", nullable = false)
    private boolean criticalTask = false;

    @Column(name = "scheduled_date", nullable = false)
    private LocalDate scheduledDate;

    @Column(name = "scheduled_time", nullable = false)
    private LocalTime scheduledTime;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_caregiver_id",
            foreignKey = @ForeignKey(name = "fk_tasks_assigned_caregiver"))
    private User assignedCaregiver;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_tasks_created_by"))
    private User createdBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private TaskStatus status;

    @Builder.Default
    @Column(name = "reminder_sent", nullable = false)
    private boolean reminderSent = false;

    @Builder.Default
    @Column(name = "overdue_notified", nullable = false)
    private boolean overdueNotified = false;

    @Builder.Default
    @Column(name = "escalated", nullable = false)
    private boolean escalated = false;

    @Builder.Default
    @Column(name = "caregiver_confirmed", nullable = false)
    private boolean caregiverConfirmed = false;

    @Builder.Default
    @Column(name = "patient_confirmed", nullable = false)
    private boolean patientConfirmed = false;

    @Column(name = "patient_confirmed_at")
    private LocalDateTime patientConfirmedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "completed_by_id",
            foreignKey = @ForeignKey(name = "fk_tasks_completed_by"))
    private User completedBy;

    @Column(name = "completion_notes", columnDefinition = "TEXT")
    private String completionNotes;

    public LocalDateTime getScheduledDateTime() {
        return LocalDateTime.of(scheduledDate, scheduledTime);
    }
}

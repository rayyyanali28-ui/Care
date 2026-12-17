package com.careweave.entity;

import com.careweave.entity.enums.EscalationSourceType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "escalation_logs",
        indexes = {
                @Index(name = "idx_esc_family_resolved", columnList = "family_id, resolved"),
                @Index(name = "idx_esc_task", columnList = "care_task_id"),
                @Index(name = "idx_esc_request", columnList = "patient_request_id")
        })
public class EscalationLog extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "family_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_esc_family"))
    private Family family;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 30)
    private EscalationSourceType sourceType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "care_task_id",
            foreignKey = @ForeignKey(name = "fk_esc_task"))
    private CareTask careTask;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_request_id",
            foreignKey = @ForeignKey(name = "fk_esc_request"))
    private PatientRequest patientRequest;

    @Builder.Default
    @Column(name = "escalation_level", nullable = false)
    private Integer escalationLevel = 1;

    @Column(name = "reason", nullable = false, length = 255)
    private String reason;

    @Column(name = "notified_user_ids", length = 255)
    private String notifiedUserIds;

    @Builder.Default
    @Column(name = "resolved", nullable = false)
    private boolean resolved = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by_id",
            foreignKey = @ForeignKey(name = "fk_esc_resolved_by"))
    private User resolvedBy;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;
}

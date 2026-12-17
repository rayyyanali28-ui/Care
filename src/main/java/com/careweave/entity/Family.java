package com.careweave.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "families",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_families_invite_code", columnNames = "invite_code")
        },
        indexes = {
                @Index(name = "idx_families_invite_code", columnList = "invite_code")
        })
public class Family extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "family_name", nullable = false, length = 150)
    private String familyName;

    @Column(name = "invite_code", nullable = false, length = 20)
    private String inviteCode;

    @Column(name = "care_summary", columnDefinition = "TEXT")
    private String careSummary;

    @Builder.Default
    @Column(name = "reminder_minutes_before", nullable = false)
    private Integer reminderMinutesBefore = 15;

    @Builder.Default
    @Column(name = "overdue_grace_minutes", nullable = false)
    private Integer overdueGraceMinutes = 15;

    @Builder.Default
    @Column(name = "request_escalation_minutes", nullable = false)
    private Integer requestEscalationMinutes = 10;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_user_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_families_created_by"))
    private User createdBy;
}

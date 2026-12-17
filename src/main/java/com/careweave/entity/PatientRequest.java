package com.careweave.entity;

import com.careweave.entity.enums.RequestCategory;
import com.careweave.entity.enums.RequestPriority;
import com.careweave.entity.enums.RequestStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "patient_requests",
        indexes = {
                @Index(name = "idx_pr_family_status", columnList = "family_id, status"),
                @Index(name = "idx_pr_patient", columnList = "patient_id"),
                @Index(name = "idx_pr_created", columnList = "created_at")
        })
public class PatientRequest extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "family_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_pr_family"))
    private Family family;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_pr_patient"))
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requested_by_user_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_pr_requested_by"))
    private User requestedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 40)
    private RequestCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private RequestPriority priority;

    @Column(name = "details", columnDefinition = "TEXT")
    private String details;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private RequestStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "routed_caregiver_id",
            foreignKey = @ForeignKey(name = "fk_pr_routed_caregiver"))
    private User routedCaregiver;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accepted_by_id",
            foreignKey = @ForeignKey(name = "fk_pr_accepted_by"))
    private User acceptedBy;

    @Column(name = "accepted_at")
    private LocalDateTime acceptedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by_id",
            foreignKey = @ForeignKey(name = "fk_pr_resolved_by"))
    private User resolvedBy;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "resolution_notes", columnDefinition = "TEXT")
    private String resolutionNotes;

    @Builder.Default
    @Column(name = "escalated", nullable = false)
    private boolean escalated = false;
}

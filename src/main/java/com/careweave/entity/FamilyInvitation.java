package com.careweave.entity;

import com.careweave.entity.enums.InvitationStatus;
import com.careweave.entity.enums.Role;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "family_invitations",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_fi_token", columnNames = "invite_token")
        },
        indexes = {
                @Index(name = "idx_fi_family", columnList = "family_id"),
                @Index(name = "idx_fi_email", columnList = "invited_email")
        })
public class FamilyInvitation extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "family_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_fi_family"))
    private Family family;

    @Column(name = "invited_email", nullable = false, length = 160)
    private String invitedEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "invited_role", nullable = false, length = 30)
    private Role invitedRole;

    @Column(name = "relationship_label", length = 80)
    private String relationshipLabel;

    @Column(name = "invite_token", nullable = false, length = 64)
    private String inviteToken;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invited_by_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_fi_invited_by"))
    private User invitedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private InvitationStatus status;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;
}

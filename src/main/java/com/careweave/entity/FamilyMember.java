package com.careweave.entity;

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
@Table(name = "family_members",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_family_member_pair", columnNames = {"family_id", "user_id"})
        },
        indexes = {
                @Index(name = "idx_fm_family_id", columnList = "family_id"),
                @Index(name = "idx_fm_user_id", columnList = "user_id")
        })
public class FamilyMember extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "family_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_fm_family"))
    private Family family;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_fm_user"))
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "member_role", nullable = false, length = 30)
    private Role memberRole;

    @Column(name = "relationship_label", length = 80)
    private String relationshipLabel;

    @Builder.Default
    @Column(name = "is_primary_contact", nullable = false)
    private boolean primaryContact = false;

    @Builder.Default
    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "joined_at", nullable = false)
    private LocalDateTime joinedAt;

    @Override
    protected void onCreate() {
        super.onCreate();
        if (this.joinedAt == null) {
            this.joinedAt = LocalDateTime.now();
        }
    }
}

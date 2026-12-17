package com.careweave.repository;

import com.careweave.entity.FamilyInvitation;
import com.careweave.entity.enums.InvitationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FamilyInvitationRepository extends JpaRepository<FamilyInvitation, Long> {
    List<FamilyInvitation> findByFamilyIdOrderByCreatedAtDesc(Long familyId);
    Optional<FamilyInvitation> findByInviteToken(String inviteToken);
    List<FamilyInvitation> findByFamilyIdAndStatus(Long familyId, InvitationStatus status);
}

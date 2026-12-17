package com.careweave.repository;

import com.careweave.entity.FamilyMember;
import com.careweave.entity.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FamilyMemberRepository extends JpaRepository<FamilyMember, Long> {

    @Query("SELECT fm FROM FamilyMember fm JOIN FETCH fm.user JOIN FETCH fm.family WHERE fm.user.id = :userId AND fm.active = true ORDER BY fm.joinedAt ASC")
    List<FamilyMember> findActiveMembershipsByUserId(@Param("userId") Long userId);

    @Query("SELECT fm FROM FamilyMember fm JOIN FETCH fm.user JOIN FETCH fm.family WHERE fm.family.id = :familyId AND fm.user.id = :userId AND fm.active = true")
    Optional<FamilyMember> findActiveMembership(@Param("familyId") Long familyId, @Param("userId") Long userId);

    @Query("SELECT fm FROM FamilyMember fm JOIN FETCH fm.user WHERE fm.family.id = :familyId ORDER BY fm.active DESC, fm.primaryContact DESC, fm.joinedAt ASC")
    List<FamilyMember> findByFamilyIdWithUser(@Param("familyId") Long familyId);

    @Query("SELECT fm FROM FamilyMember fm JOIN FETCH fm.user WHERE fm.family.id = :familyId AND fm.active = true AND fm.memberRole IN :roles")
    List<FamilyMember> findActiveCaregivers(@Param("familyId") Long familyId, @Param("roles") List<Role> roles);

    Optional<FamilyMember> findByIdAndFamilyId(Long id, Long familyId);

    boolean existsByFamilyIdAndUserIdAndActiveTrue(Long familyId, Long userId);
}

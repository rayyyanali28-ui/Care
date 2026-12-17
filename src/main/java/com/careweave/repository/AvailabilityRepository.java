package com.careweave.repository;

import com.careweave.entity.Availability;
import com.careweave.entity.enums.AvailabilityStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {

    @Query("SELECT a FROM Availability a JOIN FETCH a.user WHERE a.family.id = :familyId ORDER BY a.status ASC, a.user.fullName ASC")
    List<Availability> findByFamilyIdWithUser(@Param("familyId") Long familyId);

    Optional<Availability> findByFamilyIdAndUserId(Long familyId, Long userId);

    @Query("SELECT a FROM Availability a JOIN FETCH a.user WHERE a.family.id = :familyId AND a.status = :status")
    List<Availability> findByFamilyIdAndStatus(@Param("familyId") Long familyId, @Param("status") AvailabilityStatus status);
}

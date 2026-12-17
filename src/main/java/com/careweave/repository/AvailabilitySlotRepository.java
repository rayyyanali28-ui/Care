package com.careweave.repository;

import com.careweave.entity.AvailabilitySlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AvailabilitySlotRepository extends JpaRepository<AvailabilitySlot, Long> {

    @Query("SELECT s FROM AvailabilitySlot s JOIN FETCH s.user WHERE s.family.id = :familyId AND s.active = true ORDER BY s.dayOfWeek ASC, s.startTime ASC")
    List<AvailabilitySlot> findActiveByFamilyId(@Param("familyId") Long familyId);

    List<AvailabilitySlot> findByFamilyIdAndUserIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(Long familyId, Long userId);

    Optional<AvailabilitySlot> findByIdAndFamilyId(Long id, Long familyId);
}

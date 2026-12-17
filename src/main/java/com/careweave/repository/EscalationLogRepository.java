package com.careweave.repository;

import com.careweave.entity.EscalationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EscalationLogRepository extends JpaRepository<EscalationLog, Long> {

    @Query("SELECT e FROM EscalationLog e LEFT JOIN FETCH e.careTask LEFT JOIN FETCH e.patientRequest WHERE e.family.id = :familyId AND e.resolved = false ORDER BY e.createdAt DESC")
    List<EscalationLog> findActiveByFamilyId(@Param("familyId") Long familyId);

    @Query("SELECT e FROM EscalationLog e LEFT JOIN FETCH e.careTask LEFT JOIN FETCH e.patientRequest WHERE e.family.id = :familyId ORDER BY e.createdAt DESC")
    List<EscalationLog> findAllByFamilyId(@Param("familyId") Long familyId);

    List<EscalationLog> findByCareTaskIdAndResolvedFalse(Long careTaskId);

    List<EscalationLog> findByPatientRequestIdAndResolvedFalse(Long patientRequestId);
}

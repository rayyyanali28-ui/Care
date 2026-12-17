package com.careweave.repository;

import com.careweave.entity.PatientRequest;
import com.careweave.entity.enums.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PatientRequestRepository extends JpaRepository<PatientRequest, Long> {

    @Query("SELECT r FROM PatientRequest r LEFT JOIN FETCH r.routedCaregiver LEFT JOIN FETCH r.acceptedBy LEFT JOIN FETCH r.resolvedBy JOIN FETCH r.patient WHERE r.family.id = :familyId ORDER BY r.createdAt DESC")
    List<PatientRequest> findByFamilyIdOrderByCreatedAtDesc(@Param("familyId") Long familyId);

    @Query("SELECT r FROM PatientRequest r LEFT JOIN FETCH r.routedCaregiver LEFT JOIN FETCH r.acceptedBy LEFT JOIN FETCH r.resolvedBy JOIN FETCH r.patient WHERE r.family.id = :familyId AND r.status <> :excludedStatus ORDER BY r.priority DESC, r.createdAt DESC")
    List<PatientRequest> findActiveByFamilyId(@Param("familyId") Long familyId, @Param("excludedStatus") RequestStatus excludedStatus);

    @Query("SELECT r FROM PatientRequest r LEFT JOIN FETCH r.routedCaregiver LEFT JOIN FETCH r.acceptedBy LEFT JOIN FETCH r.resolvedBy JOIN FETCH r.patient WHERE r.id = :id AND r.family.id = :familyId")
    Optional<PatientRequest> findByIdAndFamilyId(@Param("id") Long id, @Param("familyId") Long familyId);

    @Query("SELECT r FROM PatientRequest r JOIN FETCH r.family JOIN FETCH r.patient WHERE r.status IN :statuses AND r.escalated = false")
    List<PatientRequest> findPendingForEscalation(@Param("statuses") List<RequestStatus> statuses);
}

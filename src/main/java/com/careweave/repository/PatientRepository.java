package com.careweave.repository;

import com.careweave.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByFamilyId(Long familyId);
    Optional<Patient> findByUserId(Long userId);
    Optional<Patient> findByIdAndFamilyId(Long id, Long familyId);
}

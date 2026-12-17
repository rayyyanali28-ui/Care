package com.careweave.repository;

import com.careweave.entity.CareTask;
import com.careweave.entity.enums.TaskCategory;
import com.careweave.entity.enums.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CareTaskRepository extends JpaRepository<CareTask, Long> {

    @Query("SELECT t FROM CareTask t LEFT JOIN FETCH t.assignedCaregiver LEFT JOIN FETCH t.completedBy LEFT JOIN FETCH t.patient WHERE t.id = :id AND t.family.id = :familyId")
    Optional<CareTask> findByIdAndFamilyIdWithDetails(@Param("id") Long id, @Param("familyId") Long familyId);

    @Query("SELECT t FROM CareTask t LEFT JOIN FETCH t.assignedCaregiver LEFT JOIN FETCH t.patient WHERE t.family.id = :familyId AND t.scheduledDate = :date ORDER BY t.scheduledTime ASC")
    List<CareTask> findByFamilyIdAndScheduledDate(@Param("familyId") Long familyId, @Param("date") LocalDate date);

    @Query("SELECT t FROM CareTask t LEFT JOIN FETCH t.assignedCaregiver LEFT JOIN FETCH t.patient WHERE t.family.id = :familyId " +
           "AND (:category IS NULL OR t.category = :category) " +
           "AND (:status IS NULL OR t.status = :status) " +
           "AND (:scheduledDate IS NULL OR t.scheduledDate = :scheduledDate) " +
           "ORDER BY t.scheduledDate ASC, t.scheduledTime ASC")
    List<CareTask> findFilteredTasks(@Param("familyId") Long familyId,
                                     @Param("category") TaskCategory category,
                                     @Param("status") TaskStatus status,
                                     @Param("scheduledDate") LocalDate scheduledDate);

    @Query("SELECT t FROM CareTask t LEFT JOIN FETCH t.assignedCaregiver LEFT JOIN FETCH t.patient WHERE t.family.id = :familyId AND t.status IN :statuses ORDER BY t.scheduledDate ASC, t.scheduledTime ASC")
    List<CareTask> findByFamilyIdAndStatusIn(@Param("familyId") Long familyId, @Param("statuses") List<TaskStatus> statuses);

    @Query("SELECT t FROM CareTask t JOIN FETCH t.family JOIN FETCH t.patient LEFT JOIN FETCH t.assignedCaregiver WHERE t.status NOT IN :terminalStatuses")
    List<CareTask> findAllActiveForScheduler(@Param("terminalStatuses") List<TaskStatus> terminalStatuses);

    @Query("SELECT t FROM CareTask t LEFT JOIN FETCH t.assignedCaregiver LEFT JOIN FETCH t.completedBy WHERE t.family.id = :familyId AND t.patient.id = :patientId ORDER BY t.scheduledDate DESC, t.scheduledTime DESC")
    List<CareTask> findByFamilyAndPatient(@Param("familyId") Long familyId, @Param("patientId") Long patientId);

    long countByFamilyIdAndScheduledDate(Long familyId, LocalDate date);
    long countByFamilyIdAndScheduledDateAndStatus(Long familyId, LocalDate date, TaskStatus status);
}

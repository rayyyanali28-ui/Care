package com.careweave.repository;

import com.careweave.entity.TaskHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TaskHistoryRepository extends JpaRepository<TaskHistory, Long> {

    @Query("SELECT th FROM TaskHistory th LEFT JOIN FETCH th.actor WHERE th.task.id = :taskId AND th.family.id = :familyId ORDER BY th.createdAt DESC")
    List<TaskHistory> findByTaskIdAndFamilyId(@Param("taskId") Long taskId, @Param("familyId") Long familyId);
}

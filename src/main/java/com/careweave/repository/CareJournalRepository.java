package com.careweave.repository;

import com.careweave.entity.CareJournalEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface CareJournalRepository extends JpaRepository<CareJournalEntry, Long> {

    @Query("SELECT j FROM CareJournalEntry j JOIN FETCH j.author LEFT JOIN FETCH j.relatedTask WHERE j.family.id = :familyId " +
           "AND (:entryDate IS NULL OR j.entryDate = :entryDate) ORDER BY j.entryDate DESC, j.createdAt DESC")
    List<CareJournalEntry> findByFamilyIdAndOptionalDate(@Param("familyId") Long familyId, @Param("entryDate") LocalDate entryDate);

    @Query("SELECT j FROM CareJournalEntry j JOIN FETCH j.author WHERE j.family.id = :familyId ORDER BY j.createdAt DESC")
    List<CareJournalEntry> findRecentByFamilyId(@Param("familyId") Long familyId);
}

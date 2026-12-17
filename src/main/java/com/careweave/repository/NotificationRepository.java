package com.careweave.repository;

import com.careweave.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop30ByFamilyIdAndRecipientIdOrderByCreatedAtDesc(Long familyId, Long recipientId);

    List<Notification> findByFamilyIdAndRecipientIdOrderByCreatedAtDesc(Long familyId, Long recipientId);

    long countByFamilyIdAndRecipientIdAndReadFalse(Long familyId, Long recipientId);

    Optional<Notification> findByIdAndFamilyIdAndRecipientId(Long id, Long familyId, Long recipientId);

    @Modifying
    @Query("UPDATE Notification n SET n.read = true, n.readAt = :now WHERE n.family.id = :familyId AND n.recipient.id = :userId AND n.read = false")
    int markAllRead(@Param("familyId") Long familyId, @Param("userId") Long userId, @Param("now") LocalDateTime now);
}

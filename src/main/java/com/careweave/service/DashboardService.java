package com.careweave.service;

import com.careweave.entity.*;
import com.careweave.entity.enums.TaskCategory;
import com.careweave.entity.enums.TaskStatus;
import com.careweave.repository.*;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final CareTaskRepository careTaskRepository;
    private final PatientRepository patientRepository;
    private final EscalationLogRepository escalationLogRepository;
    private final AvailabilityService availabilityService;
    private final PatientRequestService patientRequestService;
    private final CareJournalService careJournalService;
    private final NotificationService notificationService;

    @Getter
    @Builder
    public static class FamilyDashboardData {
        private Patient patient;
        private List<CareTask> todayTasks;
        private List<CareTask> upcomingTasks;
        private List<CareTask> overdueAndEscalatedTasks;
        private List<EscalationLog> activeEscalations;
        private List<Availability> familyAvailability;
        private List<Availability> availableCaregivers;
        private List<PatientRequest> activeRequests;
        private List<CareJournalEntry> recentJournal;
        private List<Notification> recentNotifications;
        private long unreadNotificationCount;
        private long totalToday;
        private long completedToday;
        private long pendingToday;
        private long unclaimedCount;
        private long overdueCount;
        private int progressPercent;
    }

    @Getter
    @Builder
    public static class PatientDashboardData {
        private Patient patient;
        private List<CareTask> todaySchedule;
        private List<CareTask> upcomingMedications;
        private List<CareTask> awaitingPatientConfirmation;
        private List<CareTask> confirmedCare;
        private List<PatientRequest> recentRequests;
        private List<Availability> availableCaregivers;
        private List<Notification> recentNotifications;
        private long unreadNotificationCount;
    }

    @Transactional(readOnly = true)
    public FamilyDashboardData loadFamilyDashboard(Family family, User currentUser) {
        Long familyId = family.getId();
        LocalDate today = LocalDate.now();
        Patient patient = patientRepository.findByFamilyId(familyId).orElse(null);

        List<CareTask> todayTasks = careTaskRepository.findByFamilyIdAndScheduledDate(familyId, today);
        List<CareTask> activeTasks = todayTasks.stream()
                .filter(t -> t.getStatus() != TaskStatus.CANCELLED)
                .toList();

        long totalToday = activeTasks.size();
        long completedToday = activeTasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        long unclaimedCount = activeTasks.stream().filter(t -> t.getStatus() == TaskStatus.UNCLAIMED).count();
        long overdueCount = activeTasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.OVERDUE || t.getStatus() == TaskStatus.ESCALATED)
                .count();
        long pendingToday = Math.max(0, totalToday - completedToday);
        int progressPercent = totalToday == 0 ? 0 : (int) Math.round((completedToday * 100.0) / totalToday);

        List<CareTask> overdueAndEscalated = careTaskRepository.findByFamilyIdAndStatusIn(
                familyId, List.of(TaskStatus.OVERDUE, TaskStatus.ESCALATED));

        LocalTime now = LocalTime.now();
        List<CareTask> upcomingTasks = activeTasks.stream()
                .filter(t -> t.getStatus() != TaskStatus.COMPLETED && !t.getScheduledTime().isBefore(now.minusMinutes(30)))
                .limit(5)
                .toList();

        return FamilyDashboardData.builder()
                .patient(patient)
                .todayTasks(activeTasks)
                .upcomingTasks(upcomingTasks)
                .overdueAndEscalatedTasks(overdueAndEscalated)
                .activeEscalations(escalationLogRepository.findActiveByFamilyId(familyId))
                .familyAvailability(availabilityService.getFamilyAvailability(familyId))
                .availableCaregivers(availabilityService.getAvailableCaregivers(familyId))
                .activeRequests(patientRequestService.getActiveRequests(familyId))
                .recentJournal(careJournalService.getRecentEntries(familyId, 6))
                .recentNotifications(notificationService.getRecentForUser(familyId, currentUser.getId()))
                .unreadNotificationCount(notificationService.getUnreadCount(familyId, currentUser.getId()))
                .totalToday(totalToday)
                .completedToday(completedToday)
                .pendingToday(pendingToday)
                .unclaimedCount(unclaimedCount)
                .overdueCount(overdueCount)
                .progressPercent(progressPercent)
                .build();
    }

    @Transactional(readOnly = true)
    public PatientDashboardData loadPatientDashboard(Family family, User patientUser) {
        Long familyId = family.getId();
        LocalDate today = LocalDate.now();
        Patient patient = patientRepository.findByFamilyId(familyId).orElse(null);

        List<CareTask> todaySchedule = careTaskRepository.findByFamilyIdAndScheduledDate(familyId, today).stream()
                .filter(t -> t.getStatus() != TaskStatus.CANCELLED)
                .toList();

        List<CareTask> upcomingMedications = todaySchedule.stream()
                .filter(t -> t.getCategory() == TaskCategory.MEDICATION && t.getStatus() != TaskStatus.COMPLETED)
                .toList();

        List<CareTask> allPatientTasks = patient != null
                ? careTaskRepository.findByFamilyAndPatient(familyId, patient.getId())
                : List.of();

        List<CareTask> awaitingConfirm = allPatientTasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.COMPLETED && !t.isPatientConfirmed())
                .limit(8)
                .toList();

        List<CareTask> confirmedCare = allPatientTasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.COMPLETED && t.isPatientConfirmed())
                .limit(8)
                .toList();

        return PatientDashboardData.builder()
                .patient(patient)
                .todaySchedule(todaySchedule)
                .upcomingMedications(upcomingMedications)
                .awaitingPatientConfirmation(awaitingConfirm)
                .confirmedCare(confirmedCare)
                .recentRequests(patientRequestService.getAllRequests(familyId).stream().limit(6).toList())
                .availableCaregivers(availabilityService.getAvailableCaregivers(familyId))
                .recentNotifications(notificationService.getRecentForUser(familyId, patientUser.getId()))
                .unreadNotificationCount(notificationService.getUnreadCount(familyId, patientUser.getId()))
                .build();
    }
}

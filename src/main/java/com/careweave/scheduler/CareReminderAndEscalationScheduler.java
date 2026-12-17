package com.careweave.scheduler;

import com.careweave.entity.*;
import com.careweave.entity.enums.*;
import com.careweave.repository.*;
import com.careweave.service.AvailabilityService;
import com.careweave.service.CareTaskService;
import com.careweave.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class CareReminderAndEscalationScheduler {

    private final CareTaskRepository careTaskRepository;
    private final PatientRequestRepository patientRequestRepository;
    private final EscalationLogRepository escalationLogRepository;
    private final AvailabilityService availabilityService;
    private final NotificationService notificationService;
    private final CareTaskService careTaskService;

    @Scheduled(fixedRateString = "${careweave.scheduler.fixed-rate-ms:30000}")
    @Transactional
    public void monitorCareTasksAndRequests() {
        LocalDateTime now = LocalDateTime.now();
        processTaskRemindersAndEscalations(now);
        processPatientRequestEscalations(now);
    }

    protected void processTaskRemindersAndEscalations(LocalDateTime now) {
        List<CareTask> activeTasks = careTaskRepository.findAllActiveForScheduler(
                List.of(TaskStatus.COMPLETED, TaskStatus.CANCELLED));

        for (CareTask task : activeTasks) {
            Family family = task.getFamily();
            LocalDateTime scheduledAt = task.getScheduledDateTime();
            int reminderLeadMins = family.getReminderMinutesBefore() != null ? family.getReminderMinutesBefore() : 15;
            int graceMins = family.getOverdueGraceMinutes() != null ? family.getOverdueGraceMinutes() : 15;

            LocalDateTime reminderAt = scheduledAt.minusMinutes(reminderLeadMins);
            LocalDateTime overdueAt = scheduledAt.plusMinutes(graceMins);

            // 1. Upcoming reminder (sent once)
            if (!task.isReminderSent() && !now.isBefore(reminderAt) && now.isBefore(overdueAt)) {
                task.setReminderSent(true);
                careTaskRepository.save(task);

                if (task.getAssignedCaregiver() != null) {
                    notificationService.notifyUser(
                            family,
                            task.getAssignedCaregiver(),
                            NotificationType.UPCOMING_REMINDER,
                            "Upcoming Care Reminder: " + task.getTitle(),
                            "Scheduled at " + task.getScheduledTime() + " for " + task.getPatient().getFullName() + ".",
                            task.isCriticalTask() ? NotificationSeverity.WARNING : NotificationSeverity.INFO,
                            "CARE_TASK",
                            task.getId()
                    );
                } else {
                    notificationService.notifyAllCaregivers(
                            family,
                            null,
                            NotificationType.UPCOMING_REMINDER,
                            "Unclaimed Task Starting Soon: " + task.getTitle(),
                            "Scheduled at " + task.getScheduledTime() + " and still unclaimed. Please assign or claim it.",
                            NotificationSeverity.WARNING,
                            "CARE_TASK",
                            task.getId()
                    );
                }
            }

            // 2. Overdue check after grace period (neutral language, human follow-up required)
            if (!now.isBefore(overdueAt) && !task.isOverdueNotified()) {
                TaskStatus prev = task.getStatus();
                task.setOverdueNotified(true);
                if (task.getStatus() != TaskStatus.ESCALATED) {
                    task.setStatus(TaskStatus.OVERDUE);
                }
                careTaskRepository.save(task);

                careTaskService.logHistory(
                        family,
                        task,
                        null,
                        TaskAction.MARKED_OVERDUE,
                        prev,
                        task.getStatus(),
                        "Care confirmation overdue after " + graceMins + "-minute grace period. Human follow-up requested."
                );

                if (task.getAssignedCaregiver() != null) {
                    notificationService.notifyUser(
                            family,
                            task.getAssignedCaregiver(),
                            NotificationType.OVERDUE_TASK,
                            "Care confirmation overdue: " + task.getTitle(),
                            "Scheduled at " + task.getScheduledTime() + ". Please confirm completion or reassign if unavailable.",
                            NotificationSeverity.WARNING,
                            "CARE_TASK",
                            task.getId()
                    );
                } else {
                    notificationService.notifyAllCaregivers(
                            family,
                            null,
                            NotificationType.OVERDUE_TASK,
                            "Care confirmation overdue (Unclaimed): " + task.getTitle(),
                            "Scheduled at " + task.getScheduledTime() + ". Please follow up and claim this task.",
                            NotificationSeverity.WARNING,
                            "CARE_TASK",
                            task.getId()
                    );
                }
            }

            // 3. Critical task escalation to other available caregivers
            if (task.isCriticalTask() && !now.isBefore(overdueAt) && !task.isEscalated()) {
                TaskStatus prev = task.getStatus();
                task.setEscalated(true);
                task.setStatus(TaskStatus.ESCALATED);
                careTaskRepository.save(task);

                List<Availability> available = availabilityService.getAvailableCaregivers(family.getId());
                String notifiedIds = available.stream()
                        .map(a -> String.valueOf(a.getUser().getId()))
                        .collect(Collectors.joining(","));

                escalationLogRepository.save(EscalationLog.builder()
                        .family(family)
                        .sourceType(EscalationSourceType.CARE_TASK)
                        .careTask(task)
                        .escalationLevel(1)
                        .reason("Care confirmation overdue for critical task \"" + task.getTitle() + "\" — human follow-up requested.")
                        .notifiedUserIds(notifiedIds)
                        .resolved(false)
                        .build());

                careTaskService.logHistory(
                        family,
                        task,
                        null,
                        TaskAction.ESCALATED,
                        prev,
                        TaskStatus.ESCALATED,
                        "Critical task escalated to available family caregivers for follow-up."
                );

                notificationService.notifyAllCaregivers(
                        family,
                        null,
                        NotificationType.ESCALATION_ALERT,
                        "Care confirmation overdue — Escalation: " + task.getTitle(),
                        "Critical care task scheduled at " + task.getScheduledTime()
                                + " has not yet been confirmed. Please follow up or claim this task.",
                        NotificationSeverity.CRITICAL,
                        "CARE_TASK",
                        task.getId()
                );

                notificationService.broadcastFamilyEvent(
                        family.getId(),
                        NotificationType.ESCALATION_ALERT,
                        "Care Confirmation Overdue",
                        task.getTitle(),
                        NotificationSeverity.CRITICAL,
                        "CARE_TASK",
                        task.getId(),
                        "TASK_UPDATED"
                );
            }
        }
    }

    protected void processPatientRequestEscalations(LocalDateTime now) {
        List<PatientRequest> pendingRequests = patientRequestRepository.findPendingForEscalation(
                List.of(RequestStatus.OPEN, RequestStatus.ROUTED, RequestStatus.AWAITING_ASSISTANCE));

        for (PatientRequest request : pendingRequests) {
            Family family = request.getFamily();
            int timeoutMins = family.getRequestEscalationMinutes() != null ? family.getRequestEscalationMinutes() : 10;
            LocalDateTime escalateAt = request.getCreatedAt().plusMinutes(timeoutMins);

            if (!now.isBefore(escalateAt)) {
                request.setEscalated(true);
                request.setStatus(RequestStatus.AWAITING_ASSISTANCE);
                patientRequestRepository.save(request);

                escalationLogRepository.save(EscalationLog.builder()
                        .family(family)
                        .sourceType(EscalationSourceType.PATIENT_REQUEST)
                        .patientRequest(request)
                        .escalationLevel(1)
                        .reason("Patient request (" + request.getCategory().getDisplayName() + ") awaiting caregiver response after " + timeoutMins + " minutes.")
                        .resolved(false)
                        .build());

                notificationService.notifyAllCaregivers(
                        family,
                        null,
                        NotificationType.ESCALATION_ALERT,
                        "Patient Request Awaiting Assistance: " + request.getCategory().getDisplayName(),
                        request.getPatient().getFullName() + " is still waiting for assistance. Please accept and respond.",
                        NotificationSeverity.CRITICAL,
                        "PATIENT_REQUEST",
                        request.getId()
                );

                notificationService.broadcastFamilyEvent(
                        family.getId(),
                        NotificationType.ESCALATION_ALERT,
                        "Patient Request Awaiting Assistance",
                        request.getCategory().getDisplayName(),
                        NotificationSeverity.CRITICAL,
                        "PATIENT_REQUEST",
                        request.getId(),
                        "REQUEST_UPDATED"
                );
            }
        }
    }
}

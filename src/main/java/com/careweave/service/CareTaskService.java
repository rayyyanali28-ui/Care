package com.careweave.service;

import com.careweave.dto.CareTaskFormDto;
import com.careweave.dto.CompleteTaskDto;
import com.careweave.entity.*;
import com.careweave.entity.enums.*;
import com.careweave.exception.BusinessValidationException;
import com.careweave.exception.ResourceNotFoundException;
import com.careweave.exception.WorkspaceAccessException;
import com.careweave.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CareTaskService {

    private final CareTaskRepository careTaskRepository;
    private final TaskHistoryRepository taskHistoryRepository;
    private final FamilyRepository familyRepository;
    private final PatientRepository patientRepository;
    private final FamilyMemberRepository familyMemberRepository;
    private final EscalationLogRepository escalationLogRepository;
    private final AvailabilityService availabilityService;
    private final NotificationService notificationService;
    private final CareJournalService careJournalService;

    @Transactional
    public CareTask createTask(Long familyId, User actor, CareTaskFormDto form) {
        Family family = familyRepository.findById(familyId)
                .orElseThrow(() -> new ResourceNotFoundException("Family workspace not found."));
        Patient patient = patientRepository.findByFamilyId(familyId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient record not found for workspace."));

        User assignee = resolveValidatedCaregiver(familyId, form.getAssignedCaregiverId(), form.isConfirmUnavailableAssignment());
        TaskStatus initialStatus = assignee != null ? TaskStatus.ASSIGNED : TaskStatus.UNCLAIMED;

        CareTask task = CareTask.builder()
                .family(family)
                .patient(patient)
                .title(form.getTitle().trim())
                .description(StringUtils.hasText(form.getDescription()) ? form.getDescription().trim() : null)
                .category(form.getCategory())
                .priority(form.getPriority())
                .criticalTask(form.isCriticalTask() || form.getPriority() == TaskPriority.CRITICAL)
                .scheduledDate(form.getScheduledDate())
                .scheduledTime(form.getScheduledTime())
                .assignedCaregiver(assignee)
                .createdBy(actor)
                .status(initialStatus)
                .build();

        CareTask saved = careTaskRepository.save(task);
        logHistory(family, saved, actor, TaskAction.CREATED, null, initialStatus,
                assignee != null ? "Task created and assigned to " + assignee.getFullName() : "Task created as unclaimed");

        if (assignee != null) {
            notificationService.notifyUser(
                    family,
                    assignee,
                    NotificationType.TASK_ASSIGNED,
                    "New Care Task Assigned: " + saved.getTitle(),
                    "Scheduled for " + saved.getScheduledDate() + " at " + saved.getScheduledTime() + ".",
                    saved.isCriticalTask() ? NotificationSeverity.WARNING : NotificationSeverity.INFO,
                    "CARE_TASK",
                    saved.getId()
            );
        } else {
            notificationService.notifyAllCaregivers(
                    family,
                    actor,
                    NotificationType.WORKSPACE_EVENT,
                    "Unclaimed Task Needs a Caregiver",
                    "\"" + saved.getTitle() + "\" scheduled for " + saved.getScheduledTime() + " is waiting to be claimed.",
                    NotificationSeverity.INFO,
                    "CARE_TASK",
                    saved.getId()
            );
        }

        notificationService.broadcastFamilyEvent(familyId, NotificationType.TASK_ASSIGNED,
                "Task Created", saved.getTitle(), NotificationSeverity.INFO, "CARE_TASK", saved.getId(), "TASK_UPDATED");
        return saved;
    }

    @Transactional
    public CareTask updateTask(Long familyId, Long taskId, User actor, CareTaskFormDto form) {
        CareTask task = getTaskDetail(familyId, taskId);
        if (task.getStatus().isTerminal()) {
            throw new BusinessValidationException("Completed or cancelled tasks cannot be edited.");
        }

        User previousAssignee = task.getAssignedCaregiver();
        User newAssignee = resolveValidatedCaregiver(familyId, form.getAssignedCaregiverId(), form.isConfirmUnavailableAssignment());

        TaskStatus prevStatus = task.getStatus();
        task.setTitle(form.getTitle().trim());
        task.setDescription(StringUtils.hasText(form.getDescription()) ? form.getDescription().trim() : null);
        task.setCategory(form.getCategory());
        task.setPriority(form.getPriority());
        task.setCriticalTask(form.isCriticalTask() || form.getPriority() == TaskPriority.CRITICAL);
        task.setScheduledDate(form.getScheduledDate());
        task.setScheduledTime(form.getScheduledTime());
        task.setAssignedCaregiver(newAssignee);

        if (newAssignee == null) {
            task.setStatus(TaskStatus.UNCLAIMED);
        } else if (task.getStatus() == TaskStatus.UNCLAIMED) {
            task.setStatus(TaskStatus.ASSIGNED);
        }

        CareTask saved = careTaskRepository.save(task);
        logHistory(task.getFamily(), saved, actor, TaskAction.EDITED, prevStatus, saved.getStatus(), "Task details updated");

        if (newAssignee != null && (previousAssignee == null || !previousAssignee.getId().equals(newAssignee.getId()))) {
            notificationService.notifyUser(
                    task.getFamily(),
                    newAssignee,
                    NotificationType.TASK_ASSIGNED,
                    "Task Assigned: " + saved.getTitle(),
                    "You were assigned to handle this task at " + saved.getScheduledTime() + ".",
                    NotificationSeverity.INFO,
                    "CARE_TASK",
                    saved.getId()
            );
        }
        notificationService.broadcastFamilyEvent(familyId, NotificationType.TASK_ASSIGNED,
                "Task Updated", saved.getTitle(), NotificationSeverity.INFO, "CARE_TASK", saved.getId(), "TASK_UPDATED");
        return saved;
    }

    @Transactional
    public void cancelOrDeleteTask(Long familyId, Long taskId, User actor) {
        CareTask task = getTaskDetail(familyId, taskId);
        TaskStatus prev = task.getStatus();
        task.setStatus(TaskStatus.CANCELLED);
        careTaskRepository.save(task);
        resolveOpenEscalations(task, actor);
        logHistory(task.getFamily(), task, actor, TaskAction.CANCELLED, prev, TaskStatus.CANCELLED, "Task cancelled by " + actor.getFullName());
        notificationService.broadcastFamilyEvent(familyId, NotificationType.WORKSPACE_EVENT,
                "Task Cancelled", task.getTitle(), NotificationSeverity.INFO, "CARE_TASK", task.getId(), "TASK_UPDATED");
    }

    @Transactional
    public CareTask claimTask(Long familyId, Long taskId, User actor) {
        CareTask task = getTaskDetail(familyId, taskId);
        if (task.getStatus().isTerminal()) {
            throw new BusinessValidationException("This task is already closed.");
        }
        TaskStatus prev = task.getStatus();
        task.setAssignedCaregiver(actor);
        task.setStatus(TaskStatus.ASSIGNED);
        task.setEscalated(false);
        CareTask saved = careTaskRepository.save(task);
        resolveOpenEscalations(saved, actor);

        logHistory(task.getFamily(), saved, actor, TaskAction.CLAIMED, prev, TaskStatus.ASSIGNED,
                actor.getFullName() + " took responsibility for this task.");

        notificationService.notifyAllCaregivers(
                task.getFamily(),
                actor,
                NotificationType.TASK_CLAIMED,
                "Task Claimed by " + actor.getFullName(),
                "\"" + saved.getTitle() + "\" is now owned by " + actor.getFullName() + ".",
                NotificationSeverity.SUCCESS,
                "CARE_TASK",
                saved.getId()
        );
        notificationService.broadcastFamilyEvent(familyId, NotificationType.TASK_CLAIMED,
                "Task Claimed", saved.getTitle(), NotificationSeverity.SUCCESS, "CARE_TASK", saved.getId(), "TASK_UPDATED");
        return saved;
    }

    @Transactional
    public CareTask reassignTask(Long familyId, Long taskId, Long caregiverId, User actor, boolean confirmUnavailable) {
        CareTask task = getTaskDetail(familyId, taskId);
        if (task.getStatus().isTerminal()) {
            throw new BusinessValidationException("Cannot reassign a completed or cancelled task.");
        }
        User assignee = resolveValidatedCaregiver(familyId, caregiverId, confirmUnavailable);
        if (assignee == null) {
            throw new BusinessValidationException("Please select a caregiver to reassign this task.");
        }
        TaskStatus prev = task.getStatus();
        task.setAssignedCaregiver(assignee);
        task.setStatus(TaskStatus.ASSIGNED);
        task.setEscalated(false);
        CareTask saved = careTaskRepository.save(task);
        resolveOpenEscalations(saved, actor);

        logHistory(task.getFamily(), saved, actor, TaskAction.REASSIGNED, prev, TaskStatus.ASSIGNED,
                "Reassigned to " + assignee.getFullName() + " by " + actor.getFullName());

        notificationService.notifyUser(
                task.getFamily(),
                assignee,
                NotificationType.TASK_ASSIGNED,
                "Task Reassigned to You: " + saved.getTitle(),
                actor.getFullName() + " reassigned this care task to you.",
                NotificationSeverity.INFO,
                "CARE_TASK",
                saved.getId()
        );
        notificationService.broadcastFamilyEvent(familyId, NotificationType.TASK_ASSIGNED,
                "Task Reassigned", saved.getTitle(), NotificationSeverity.INFO, "CARE_TASK", saved.getId(), "TASK_UPDATED");
        return saved;
    }

    @Transactional
    public CareTask startTask(Long familyId, Long taskId, User actor) {
        CareTask task = getTaskDetail(familyId, taskId);
        if (task.getStatus().isTerminal()) {
            throw new BusinessValidationException("Task is already closed.");
        }
        TaskStatus prev = task.getStatus();
        if (task.getAssignedCaregiver() == null) {
            task.setAssignedCaregiver(actor);
        }
        task.setStatus(TaskStatus.IN_PROGRESS);
        CareTask saved = careTaskRepository.save(task);
        logHistory(task.getFamily(), saved, actor, TaskAction.STARTED, prev, TaskStatus.IN_PROGRESS,
                actor.getFullName() + " started care activity.");
        notificationService.broadcastFamilyEvent(familyId, NotificationType.WORKSPACE_EVENT,
                "Task In Progress", saved.getTitle(), NotificationSeverity.INFO, "CARE_TASK", saved.getId(), "TASK_UPDATED");
        return saved;
    }

    @Transactional
    public CareTask completeTask(Long familyId, Long taskId, User actor, CompleteTaskDto dto) {
        CareTask task = getTaskDetail(familyId, taskId);
        if (task.getStatus() == TaskStatus.COMPLETED) {
            throw new BusinessValidationException("This task has already been completed.");
        }
        if (task.getStatus() == TaskStatus.CANCELLED) {
            throw new BusinessValidationException("Cancelled tasks cannot be completed.");
        }
        if (task.isCriticalTask() && (dto == null || !dto.isConfirmCompleted())) {
            throw new BusinessValidationException("Critical care tasks require explicit completion confirmation.");
        }

        TaskStatus prev = task.getStatus();
        if (task.getAssignedCaregiver() == null) {
            task.setAssignedCaregiver(actor);
        }
        task.setStatus(TaskStatus.COMPLETED);
        task.setCaregiverConfirmed(true);
        task.setCompletedAt(LocalDateTime.now());
        task.setCompletedBy(actor);
        String notes = (dto != null && StringUtils.hasText(dto.getCompletionNotes()))
                ? dto.getCompletionNotes().trim()
                : "Completed and confirmed by " + actor.getFullName();
        task.setCompletionNotes(notes);
        task.setEscalated(false);

        CareTask saved = careTaskRepository.save(task);
        resolveOpenEscalations(saved, actor);

        logHistory(task.getFamily(), saved, actor, TaskAction.COMPLETED, prev, TaskStatus.COMPLETED, notes);

        careJournalService.recordSystemEvent(
                task.getFamily(),
                task.getPatient(),
                actor,
                JournalEntryType.TASK_COMPLETION,
                saved.getTitle() + " completed",
                saved.getCategory().getDisplayName() + " task \"" + saved.getTitle() + "\" completed by " + actor.getFullName() + ". Notes: " + notes,
                saved
        );

        notificationService.notifyAllCaregivers(
                task.getFamily(),
                actor,
                NotificationType.TASK_COMPLETED,
                "Care Task Completed: " + saved.getTitle(),
                actor.getFullName() + " confirmed completion" + (saved.isCriticalTask() ? " (awaiting optional patient confirmation)." : "."),
                NotificationSeverity.SUCCESS,
                "CARE_TASK",
                saved.getId()
        );

        if (task.getPatient().getUser() != null) {
            notificationService.notifyUser(
                    task.getFamily(),
                    task.getPatient().getUser(),
                    NotificationType.TASK_COMPLETED,
                    "Care Completed: " + saved.getTitle(),
                    actor.getFullName() + " marked \"" + saved.getTitle() + "\" as completed. You can confirm care received on your dashboard.",
                    NotificationSeverity.SUCCESS,
                    "CARE_TASK",
                    saved.getId()
            );
        }

        notificationService.broadcastFamilyEvent(familyId, NotificationType.TASK_COMPLETED,
                "Task Completed", saved.getTitle() + " completed by " + actor.getFullName(),
                NotificationSeverity.SUCCESS, "CARE_TASK", saved.getId(), "TASK_UPDATED");
        return saved;
    }

    @Transactional
    public CareTask confirmCareByPatient(Long familyId, Long taskId, User patientUser) {
        CareTask task = getTaskDetail(familyId, taskId);
        if (task.getStatus() != TaskStatus.COMPLETED) {
            throw new BusinessValidationException("Only completed care tasks can be confirmed as received.");
        }
        if (task.isPatientConfirmed()) {
            return task;
        }
        task.setPatientConfirmed(true);
        task.setPatientConfirmedAt(LocalDateTime.now());
        CareTask saved = careTaskRepository.save(task);

        logHistory(task.getFamily(), saved, patientUser, TaskAction.PATIENT_CONFIRMED,
                TaskStatus.COMPLETED, TaskStatus.COMPLETED,
                "Patient confirmed care received.");

        notificationService.notifyAllCaregivers(
                task.getFamily(),
                patientUser,
                NotificationType.PATIENT_CONFIRMATION,
                "Patient Confirmed Care: " + saved.getTitle(),
                patientUser.getFullName() + " confirmed receiving care for \"" + saved.getTitle() + "\".",
                NotificationSeverity.SUCCESS,
                "CARE_TASK",
                saved.getId()
        );
        notificationService.broadcastFamilyEvent(familyId, NotificationType.PATIENT_CONFIRMATION,
                "Patient Confirmed Care", saved.getTitle(), NotificationSeverity.SUCCESS, "CARE_TASK", saved.getId(), "TASK_UPDATED");
        return saved;
    }

    @Transactional(readOnly = true)
    public List<CareTask> getFilteredTasks(Long familyId, TaskCategory category, TaskStatus status, LocalDate date) {
        return careTaskRepository.findFilteredTasks(familyId, category, status, date);
    }

    @Transactional(readOnly = true)
    public CareTask getTaskDetail(Long familyId, Long taskId) {
        return careTaskRepository.findByIdAndFamilyIdWithDetails(taskId, familyId)
                .orElseThrow(() -> new ResourceNotFoundException("Care task not found in this workspace."));
    }

    @Transactional(readOnly = true)
    public List<TaskHistory> getTaskHistory(Long familyId, Long taskId) {
        getTaskDetail(familyId, taskId);
        return taskHistoryRepository.findByTaskIdAndFamilyId(taskId, familyId);
    }

    public void logHistory(Family family, CareTask task, User actor, TaskAction action,
                           TaskStatus prevStatus, TaskStatus newStatus, String notes) {
        taskHistoryRepository.save(TaskHistory.builder()
                .family(family)
                .task(task)
                .actor(actor)
                .action(action)
                .previousStatus(prevStatus)
                .newStatus(newStatus)
                .notes(notes)
                .build());
    }

    private User resolveValidatedCaregiver(Long familyId, Long caregiverId, boolean confirmUnavailable) {
        if (caregiverId == null) {
            return null;
        }
        FamilyMember member = familyMemberRepository.findActiveMembership(familyId, caregiverId)
                .orElseThrow(() -> new WorkspaceAccessException("Selected caregiver does not belong to this family workspace."));
        if (!member.getMemberRole().isCaregiver()) {
            throw new BusinessValidationException("Tasks can only be assigned to family caregivers, not the patient.");
        }
        if (!confirmUnavailable && availabilityService.isCaregiverUnavailable(familyId, caregiverId)) {
            AvailabilityStatus status = availabilityService.getCaregiverStatus(familyId, caregiverId);
            throw new BusinessValidationException(
                    member.getUser().getFullName() + " is currently marked as " + status.getDisplayName()
                    + ". Choose an available caregiver or check 'Assign anyway' to confirm.");
        }
        return member.getUser();
    }

    private void resolveOpenEscalations(CareTask task, User resolver) {
        List<EscalationLog> openLogs = escalationLogRepository.findByCareTaskIdAndResolvedFalse(task.getId());
        for (EscalationLog log : openLogs) {
            log.setResolved(true);
            log.setResolvedBy(resolver);
            log.setResolvedAt(LocalDateTime.now());
            escalationLogRepository.save(log);
        }
    }
}

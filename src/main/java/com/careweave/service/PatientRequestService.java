package com.careweave.service;

import com.careweave.dto.PatientRequestFormDto;
import com.careweave.entity.*;
import com.careweave.entity.enums.*;
import com.careweave.exception.BusinessValidationException;
import com.careweave.exception.ResourceNotFoundException;
import com.careweave.repository.EscalationLogRepository;
import com.careweave.repository.PatientRepository;
import com.careweave.repository.PatientRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PatientRequestService {

    private final PatientRequestRepository patientRequestRepository;
    private final PatientRepository patientRepository;
    private final EscalationLogRepository escalationLogRepository;
    private final AvailabilityService availabilityService;
    private final NotificationService notificationService;
    private final CareJournalService careJournalService;

    @Transactional
    public PatientRequest submitRequest(Family family, User requester, PatientRequestFormDto dto) {
        Patient patient = patientRepository.findByFamilyId(family.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found for workspace."));

        RequestCategory category = dto.getCategory();
        RequestPriority priority = switch (category) {
            case EMERGENCY -> RequestPriority.EMERGENCY;
            case PAIN, WALKING_ASSISTANCE -> RequestPriority.URGENT;
            default -> RequestPriority.NORMAL;
        };

        List<Availability> availableCaregivers = availabilityService.getAvailableCaregivers(family.getId());
        User routedCaregiver = availableCaregivers.isEmpty() ? null : availableCaregivers.get(0).getUser();

        RequestStatus initialStatus = priority == RequestPriority.EMERGENCY
                ? RequestStatus.ESCALATED
                : (routedCaregiver != null ? RequestStatus.ROUTED : RequestStatus.AWAITING_ASSISTANCE);

        PatientRequest request = PatientRequest.builder()
                .family(family)
                .patient(patient)
                .requestedBy(requester)
                .category(category)
                .priority(priority)
                .details(StringUtils.hasText(dto.getDetails()) ? dto.getDetails().trim() : category.getDisplayName() + " requested by patient.")
                .status(initialStatus)
                .routedCaregiver(routedCaregiver)
                .escalated(priority == RequestPriority.EMERGENCY)
                .build();

        PatientRequest saved = patientRequestRepository.save(request);

        careJournalService.recordSystemEvent(
                family,
                patient,
                requester,
                JournalEntryType.REQUEST_ACTIVITY,
                "Patient requested " + category.getDisplayName(),
                patient.getFullName() + " submitted a request: " + category.getDisplayName()
                        + (StringUtils.hasText(dto.getDetails()) ? " (" + dto.getDetails().trim() + ")" : ""),
                null
        );

        if (priority == RequestPriority.EMERGENCY) {
            notificationService.notifyAllCaregivers(
                    family,
                    requester,
                    NotificationType.PATIENT_HELP_REQUEST,
                    "URGENT: Patient Emergency Assistance Requested",
                    patient.getFullName() + " triggered Emergency Help on CareWeave. Please check immediately — and call local emergency services (e.g., 112/911) if medically urgent.",
                    NotificationSeverity.CRITICAL,
                    "PATIENT_REQUEST",
                    saved.getId()
            );
            escalationLogRepository.save(EscalationLog.builder()
                    .family(family)
                    .sourceType(EscalationSourceType.PATIENT_REQUEST)
                    .patientRequest(saved)
                    .escalationLevel(2)
                    .reason("Emergency help button activated by patient — all caregivers alerted.")
                    .resolved(false)
                    .build());
        } else if (routedCaregiver != null) {
            notificationService.notifyUser(
                    family,
                    routedCaregiver,
                    NotificationType.PATIENT_HELP_REQUEST,
                    "Patient Help Request: " + category.getDisplayName(),
                    patient.getFullName() + " requested " + category.getDisplayName() + ". Routed to you as an available caregiver.",
                    priority == RequestPriority.URGENT ? NotificationSeverity.WARNING : NotificationSeverity.INFO,
                    "PATIENT_REQUEST",
                    saved.getId()
            );
            notificationService.broadcastFamilyEvent(
                    family.getId(),
                    NotificationType.PATIENT_HELP_REQUEST,
                    "New Patient Request",
                    patient.getFullName() + ": " + category.getDisplayName(),
                    priority == RequestPriority.URGENT ? NotificationSeverity.WARNING : NotificationSeverity.INFO,
                    "PATIENT_REQUEST",
                    saved.getId(),
                    "REQUEST_UPDATED"
            );
        } else {
            notificationService.notifyAllCaregivers(
                    family,
                    requester,
                    NotificationType.PATIENT_HELP_REQUEST,
                    "Patient Request Awaiting Assistance: " + category.getDisplayName(),
                    patient.getFullName() + " needs " + category.getDisplayName() + " (no caregiver currently marked Available).",
                    NotificationSeverity.WARNING,
                    "PATIENT_REQUEST",
                    saved.getId()
            );
        }

        return saved;
    }

    @Transactional
    public PatientRequest acceptRequest(Long familyId, Long requestId, User caregiver) {
        PatientRequest request = getRequest(familyId, requestId);
        if (request.getStatus() == RequestStatus.RESOLVED) {
            throw new BusinessValidationException("This request has already been resolved.");
        }
        request.setStatus(RequestStatus.ACCEPTED);
        request.setAcceptedBy(caregiver);
        request.setAcceptedAt(LocalDateTime.now());
        if (request.getRoutedCaregiver() == null) {
            request.setRoutedCaregiver(caregiver);
        }
        PatientRequest saved = patientRequestRepository.save(request);

        if (request.getPatient().getUser() != null) {
            notificationService.notifyUser(
                    request.getFamily(),
                    request.getPatient().getUser(),
                    NotificationType.PATIENT_HELP_REQUEST,
                    caregiver.getFullName() + " is on the way",
                    caregiver.getFullName() + " accepted your \"" + request.getCategory().getDisplayName() + "\" request.",
                    NotificationSeverity.SUCCESS,
                    "PATIENT_REQUEST",
                    saved.getId()
            );
        }
        notificationService.broadcastFamilyEvent(
                familyId, NotificationType.PATIENT_HELP_REQUEST,
                "Request Accepted", caregiver.getFullName() + " accepted " + request.getCategory().getDisplayName(),
                NotificationSeverity.SUCCESS, "PATIENT_REQUEST", saved.getId(), "REQUEST_UPDATED"
        );
        return saved;
    }

    @Transactional
    public PatientRequest resolveRequest(Long familyId, Long requestId, User caregiver, String resolutionNotes) {
        PatientRequest request = getRequest(familyId, requestId);
        if (request.getStatus() == RequestStatus.RESOLVED) {
            return request;
        }
        request.setStatus(RequestStatus.RESOLVED);
        if (request.getAcceptedBy() == null) {
            request.setAcceptedBy(caregiver);
            request.setAcceptedAt(LocalDateTime.now());
        }
        request.setResolvedBy(caregiver);
        request.setResolvedAt(LocalDateTime.now());
        request.setResolutionNotes(StringUtils.hasText(resolutionNotes)
                ? resolutionNotes.trim()
                : "Assistance provided by " + caregiver.getFullName());
        request.setEscalated(false);
        PatientRequest saved = patientRequestRepository.save(request);

        for (EscalationLog log : escalationLogRepository.findByPatientRequestIdAndResolvedFalse(saved.getId())) {
            log.setResolved(true);
            log.setResolvedBy(caregiver);
            log.setResolvedAt(LocalDateTime.now());
            escalationLogRepository.save(log);
        }

        careJournalService.recordSystemEvent(
                request.getFamily(),
                request.getPatient(),
                caregiver,
                JournalEntryType.ASSISTANCE,
                "Resolved: " + request.getCategory().getDisplayName(),
                caregiver.getFullName() + " assisted with " + request.getCategory().getDisplayName() + ". " + saved.getResolutionNotes(),
                null
        );

        if (request.getPatient().getUser() != null) {
            notificationService.notifyUser(
                    request.getFamily(),
                    request.getPatient().getUser(),
                    NotificationType.PATIENT_HELP_REQUEST,
                    "Request Completed: " + request.getCategory().getDisplayName(),
                    caregiver.getFullName() + " marked your request as resolved.",
                    NotificationSeverity.SUCCESS,
                    "PATIENT_REQUEST",
                    saved.getId()
            );
        }

        notificationService.broadcastFamilyEvent(
                familyId, NotificationType.PATIENT_HELP_REQUEST,
                "Request Resolved", request.getCategory().getDisplayName() + " resolved by " + caregiver.getFullName(),
                NotificationSeverity.SUCCESS, "PATIENT_REQUEST", saved.getId(), "REQUEST_UPDATED"
        );
        return saved;
    }

    @Transactional(readOnly = true)
    public List<PatientRequest> getAllRequests(Long familyId) {
        return patientRequestRepository.findByFamilyIdOrderByCreatedAtDesc(familyId);
    }

    @Transactional(readOnly = true)
    public List<PatientRequest> getActiveRequests(Long familyId) {
        return patientRequestRepository.findActiveByFamilyId(familyId, RequestStatus.RESOLVED);
    }

    @Transactional(readOnly = true)
    public PatientRequest getRequest(Long familyId, Long requestId) {
        return patientRequestRepository.findByIdAndFamilyId(requestId, familyId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient request not found in this workspace."));
    }
}

package com.careweave.service;

import com.careweave.dto.AvailabilitySlotDto;
import com.careweave.dto.AvailabilityUpdateDto;
import com.careweave.entity.Availability;
import com.careweave.entity.AvailabilitySlot;
import com.careweave.entity.Family;
import com.careweave.entity.FamilyMember;
import com.careweave.entity.User;
import com.careweave.entity.enums.AvailabilityStatus;
import com.careweave.entity.enums.NotificationSeverity;
import com.careweave.entity.enums.NotificationType;
import com.careweave.entity.enums.Role;
import com.careweave.exception.BusinessValidationException;
import com.careweave.exception.ResourceNotFoundException;
import com.careweave.exception.WorkspaceAccessException;
import com.careweave.repository.AvailabilityRepository;
import com.careweave.repository.AvailabilitySlotRepository;
import com.careweave.repository.FamilyMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AvailabilityService {

    private final AvailabilityRepository availabilityRepository;
    private final AvailabilitySlotRepository slotRepository;
    private final FamilyMemberRepository familyMemberRepository;
    private final NotificationService notificationService;

    @Transactional
    public Availability getOrCreateAvailability(Family family, User user) {
        return availabilityRepository.findByFamilyIdAndUserId(family.getId(), user.getId())
                .orElseGet(() -> availabilityRepository.save(Availability.builder()
                        .family(family)
                        .user(user)
                        .status(AvailabilityStatus.AVAILABLE)
                        .statusNote("Ready to coordinate")
                        .build()));
    }

    @Transactional(readOnly = true)
    public List<Availability> getFamilyAvailability(Long familyId) {
        return availabilityRepository.findByFamilyIdWithUser(familyId);
    }

    @Transactional(readOnly = true)
    public List<Availability> getAvailableCaregivers(Long familyId) {
        return availabilityRepository.findByFamilyIdAndStatus(familyId, AvailabilityStatus.AVAILABLE)
                .stream()
                .filter(a -> isCaregiverMember(familyId, a.getUser().getId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean isCaregiverUnavailable(Long familyId, Long userId) {
        Optional<Availability> avail = availabilityRepository.findByFamilyIdAndUserId(familyId, userId);
        return avail.map(a -> a.getStatus() != AvailabilityStatus.AVAILABLE).orElse(false);
    }

    @Transactional(readOnly = true)
    public AvailabilityStatus getCaregiverStatus(Long familyId, Long userId) {
        return availabilityRepository.findByFamilyIdAndUserId(familyId, userId)
                .map(Availability::getStatus)
                .orElse(AvailabilityStatus.OFFLINE);
    }

    @Transactional
    public Availability updateMyAvailability(Family family, User user, AvailabilityUpdateDto dto) {
        FamilyMember membership = familyMemberRepository.findActiveMembership(family.getId(), user.getId())
                .orElseThrow(() -> new WorkspaceAccessException("You are not a member of this workspace."));
        if (!membership.getMemberRole().isCaregiver()) {
            throw new WorkspaceAccessException("Only caregivers can update caregiver availability.");
        }

        Availability availability = getOrCreateAvailability(family, user);
        availability.setStatus(dto.getStatus());
        availability.setStatusNote(dto.getStatusNote() != null ? dto.getStatusNote().trim() : null);
        Availability saved = availabilityRepository.save(availability);

        notificationService.notifyAllCaregivers(
                family,
                user,
                NotificationType.AVAILABILITY_UPDATE,
                user.getFullName() + " is now " + dto.getStatus().getDisplayName(),
                dto.getStatusNote() != null && !dto.getStatusNote().isBlank()
                        ? dto.getStatusNote()
                        : dto.getStatus().getDescription(),
                NotificationSeverity.INFO,
                "AVAILABILITY",
                saved.getId()
        );
        notificationService.broadcastFamilyEvent(
                family.getId(),
                NotificationType.AVAILABILITY_UPDATE,
                user.getFullName() + " updated availability",
                dto.getStatus().getDisplayName(),
                NotificationSeverity.INFO,
                "AVAILABILITY",
                saved.getId(),
                "AVAILABILITY_UPDATED"
        );
        return saved;
    }

    @Transactional
    public AvailabilitySlot addRecurringSlot(Family family, User user, AvailabilitySlotDto dto) {
        if (!dto.getEndTime().isAfter(dto.getStartTime())) {
            throw new BusinessValidationException("End time must be after start time.");
        }
        Availability availability = getOrCreateAvailability(family, user);
        AvailabilitySlot slot = AvailabilitySlot.builder()
                .availability(availability)
                .family(family)
                .user(user)
                .dayOfWeek(dto.getDayOfWeek())
                .startTime(dto.getStartTime())
                .endTime(dto.getEndTime())
                .slotStatus(dto.getSlotStatus())
                .label(dto.getLabel() != null && !dto.getLabel().isBlank() ? dto.getLabel().trim() : dto.getSlotStatus().getDisplayName() + " window")
                .active(true)
                .build();
        return slotRepository.save(slot);
    }

    @Transactional
    public void removeRecurringSlot(Long familyId, Long slotId, User actor) {
        AvailabilitySlot slot = slotRepository.findByIdAndFamilyId(slotId, familyId)
                .orElseThrow(() -> new ResourceNotFoundException("Availability window not found."));
        if (!slot.getUser().getId().equals(actor.getId())) {
            throw new WorkspaceAccessException("You can only modify your own availability windows.");
        }
        slot.setActive(false);
        slotRepository.save(slot);
    }

    @Transactional(readOnly = true)
    public List<AvailabilitySlot> getFamilySlots(Long familyId) {
        return slotRepository.findActiveByFamilyId(familyId);
    }

    @Transactional(readOnly = true)
    public List<AvailabilitySlot> getMySlots(Long familyId, Long userId) {
        return slotRepository.findByFamilyIdAndUserIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(familyId, userId);
    }

    private boolean isCaregiverMember(Long familyId, Long userId) {
        return familyMemberRepository.findActiveMembership(familyId, userId)
                .map(m -> m.getMemberRole() == Role.FAMILY_ADMIN || m.getMemberRole() == Role.FAMILY_MEMBER)
                .orElse(false);
    }
}

package com.careweave.service;

import com.careweave.dto.*;
import com.careweave.entity.*;
import com.careweave.entity.enums.*;
import com.careweave.exception.BusinessValidationException;
import com.careweave.exception.ResourceNotFoundException;
import com.careweave.exception.WorkspaceAccessException;
import com.careweave.repository.*;
import com.careweave.util.InviteCodeGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthAndWorkspaceService {

    private final UserRepository userRepository;
    private final FamilyRepository familyRepository;
    private final FamilyMemberRepository familyMemberRepository;
    private final PatientRepository patientRepository;
    private final AvailabilityRepository availabilityRepository;
    private final FamilyInvitationRepository invitationRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailInvitationService emailInvitationService;
    private final NotificationService notificationService;

    @Transactional
    public User registerUser(RegisterRequest req) {
        String normalizedEmail = req.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessValidationException("An account with this email address already exists.");
        }
        if (!req.getPassword().equals(req.getConfirmPassword())) {
            throw new BusinessValidationException("Password and confirmation password do not match.");
        }

        User user = User.builder()
                .fullName(req.getFullName().trim())
                .email(normalizedEmail)
                .phoneNumber(StringUtils.hasText(req.getPhoneNumber()) ? req.getPhoneNumber().trim() : null)
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .role(req.getRole())
                .active(true)
                .build();
        user = userRepository.save(user);

        if ("JOIN".equalsIgnoreCase(req.getWorkspaceMode())) {
            if (!StringUtils.hasText(req.getInviteCode())) {
                throw new BusinessValidationException("Please enter your family invitation code to join a workspace.");
            }
            JoinFamilyRequest joinReq = new JoinFamilyRequest();
            joinReq.setInviteCode(req.getInviteCode());
            joinReq.setRelationshipLabel(req.getRelationshipLabel());
            joinFamilyByInviteCode(user, joinReq);
        } else {
            if (req.getRole() == Role.PATIENT) {
                throw new BusinessValidationException("Patient accounts must join an existing family workspace using an invitation code.");
            }
            if (!StringUtils.hasText(req.getFamilyName())) {
                throw new BusinessValidationException("Please enter a Family Workspace Name to create your workspace.");
            }
            CreateWorkspaceRequest wsReq = new CreateWorkspaceRequest();
            wsReq.setFamilyName(req.getFamilyName());
            wsReq.setPatientName(StringUtils.hasText(req.getPatientName()) ? req.getPatientName() : "Patient");
            wsReq.setPrimaryCondition(req.getPrimaryCondition());
            createWorkspace(user, wsReq);
        }

        return user;
    }

    @Transactional
    public Family createWorkspace(User creator, CreateWorkspaceRequest req) {
        if (creator.getRole() == Role.PATIENT) {
            throw new BusinessValidationException("Patient accounts join an existing family workspace using an invitation code.");
        }
        String inviteCode = generateUniqueInviteCode();
        Family family = Family.builder()
                .familyName(req.getFamilyName().trim())
                .inviteCode(inviteCode)
                .careSummary(StringUtils.hasText(req.getCareSummary()) ? req.getCareSummary().trim() : null)
                .reminderMinutesBefore(15)
                .overdueGraceMinutes(15)
                .requestEscalationMinutes(10)
                .createdBy(creator)
                .build();
        family = familyRepository.save(family);

        FamilyMember membership = FamilyMember.builder()
                .family(family)
                .user(creator)
                .memberRole(Role.FAMILY_ADMIN)
                .relationshipLabel("Primary Coordinator")
                .primaryContact(true)
                .active(true)
                .joinedAt(LocalDateTime.now())
                .build();
        familyMemberRepository.save(membership);

        // Ensure creator's global role is at least FAMILY_ADMIN when creating a workspace
        if (creator.getRole() != Role.FAMILY_ADMIN) {
            creator.setRole(Role.FAMILY_ADMIN);
            userRepository.save(creator);
        }

        Patient patient = Patient.builder()
                .family(family)
                .fullName(req.getPatientName().trim())
                .primaryCondition(StringUtils.hasText(req.getPrimaryCondition()) ? req.getPrimaryCondition().trim() : "Post-Hospitalization Recovery")
                .careInstructions("Follow scheduled medications, hydration, and mobility plan.")
                .emergencyContactName(creator.getFullName())
                .emergencyContactPhone(creator.getPhoneNumber())
                .build();
        patientRepository.save(patient);

        availabilityRepository.save(Availability.builder()
                .family(family)
                .user(creator)
                .status(AvailabilityStatus.AVAILABLE)
                .statusNote("Workspace coordinator active")
                .build());

        return family;
    }

    @Transactional
    public Family joinFamilyByInviteCode(User user, JoinFamilyRequest req) {
        Family family = familyRepository.findByInviteCodeIgnoreCase(req.getInviteCode().trim())
                .orElseThrow(() -> new BusinessValidationException("No family workspace matched that invitation code."));

        var existing = familyMemberRepository.findActiveMembership(family.getId(), user.getId());
        if (existing.isPresent()) {
            return family;
        }

        // Check if previously deactivated
        List<FamilyMember> allMembers = familyMemberRepository.findByFamilyIdWithUser(family.getId());
        FamilyMember reactivated = null;
        for (FamilyMember m : allMembers) {
            if (m.getUser().getId().equals(user.getId())) {
                m.setActive(true);
                m.setJoinedAt(LocalDateTime.now());
                if (StringUtils.hasText(req.getRelationshipLabel())) {
                    m.setRelationshipLabel(req.getRelationshipLabel().trim());
                }
                reactivated = familyMemberRepository.save(m);
                break;
            }
        }

        if (reactivated == null) {
            Role memberRole = user.getRole() == Role.PATIENT ? Role.PATIENT : Role.FAMILY_MEMBER;
            String label = StringUtils.hasText(req.getRelationshipLabel())
                    ? req.getRelationshipLabel().trim()
                    : (memberRole == Role.PATIENT ? "Patient" : "Family Caregiver");
            FamilyMember member = FamilyMember.builder()
                    .family(family)
                    .user(user)
                    .memberRole(memberRole)
                    .relationshipLabel(label)
                    .primaryContact(false)
                    .active(true)
                    .joinedAt(LocalDateTime.now())
                    .build();
            familyMemberRepository.save(member);
        }

        if (user.getRole() == Role.PATIENT) {
            Patient patient = patientRepository.findByFamilyId(family.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found for workspace."));
            patient.setUser(user);
            patientRepository.save(patient);
        } else {
            if (availabilityRepository.findByFamilyIdAndUserId(family.getId(), user.getId()).isEmpty()) {
                availabilityRepository.save(Availability.builder()
                        .family(family)
                        .user(user)
                        .status(AvailabilityStatus.AVAILABLE)
                        .statusNote("Joined care team")
                        .build());
            }
        }

        notificationService.notifyAllCaregivers(
                family,
                user,
                NotificationType.WORKSPACE_EVENT,
                user.getFullName() + " joined " + family.getFamilyName(),
                "New workspace member (" + user.getRole().getDisplayName() + ") is now connected.",
                NotificationSeverity.SUCCESS,
                "FAMILY",
                family.getId()
        );
        return family;
    }

    @Transactional
    public String regenerateInviteCode(Long familyId, User actor) {
        Family family = familyRepository.findById(familyId)
                .orElseThrow(() -> new ResourceNotFoundException("Family workspace not found."));
        String newCode = generateUniqueInviteCode();
        family.setInviteCode(newCode);
        familyRepository.save(family);
        return newCode;
    }

    @Transactional
    public boolean inviteMemberByEmail(Long familyId, User inviter, InviteMemberRequest req) {
        Family family = familyRepository.findById(familyId)
                .orElseThrow(() -> new ResourceNotFoundException("Family workspace not found."));
        String token = UUID.randomUUID().toString().replace("-", "");
        FamilyInvitation invitation = FamilyInvitation.builder()
                .family(family)
                .invitedEmail(req.getInvitedEmail().trim().toLowerCase())
                .invitedRole(req.getInvitedRole())
                .relationshipLabel(StringUtils.hasText(req.getRelationshipLabel()) ? req.getRelationshipLabel().trim() : null)
                .inviteToken(token)
                .invitedBy(inviter)
                .status(InvitationStatus.PENDING)
                .expiresAt(LocalDateTime.now().plusDays(7))
                .build();
        invitationRepository.save(invitation);
        return emailInvitationService.sendInvitationEmail(
                invitation.getInvitedEmail(),
                family.getFamilyName(),
                family.getInviteCode(),
                token,
                inviter.getFullName()
        );
    }

    @Transactional(readOnly = true)
    public List<FamilyMember> getFamilyMembers(Long familyId) {
        return familyMemberRepository.findByFamilyIdWithUser(familyId);
    }

    @Transactional(readOnly = true)
    public List<FamilyMember> getActiveCaregivers(Long familyId) {
        return familyMemberRepository.findActiveCaregivers(familyId, List.of(Role.FAMILY_ADMIN, Role.FAMILY_MEMBER));
    }

    @Transactional(readOnly = true)
    public List<FamilyInvitation> getInvitations(Long familyId) {
        return invitationRepository.findByFamilyIdOrderByCreatedAtDesc(familyId);
    }

    @Transactional
    public void deactivateMember(Long familyId, Long memberId, User actor) {
        FamilyMember target = familyMemberRepository.findByIdAndFamilyId(memberId, familyId)
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found."));
        if (target.getUser().getId().equals(actor.getId())) {
            throw new BusinessValidationException("You cannot remove your own active admin account from the workspace.");
        }
        target.setActive(false);
        familyMemberRepository.save(target);
    }

    @Transactional
    public void reactivateMember(Long familyId, Long memberId) {
        FamilyMember target = familyMemberRepository.findByIdAndFamilyId(memberId, familyId)
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found."));
        target.setActive(true);
        familyMemberRepository.save(target);
    }

    @Transactional
    public void togglePrimaryContact(Long familyId, Long memberId) {
        FamilyMember target = familyMemberRepository.findByIdAndFamilyId(memberId, familyId)
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found."));
        target.setPrimaryContact(!target.isPrimaryContact());
        familyMemberRepository.save(target);
    }

    @Transactional(readOnly = true)
    public Patient getPatientForFamily(Long familyId) {
        return patientRepository.findByFamilyId(familyId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found for this workspace."));
    }

    @Transactional
    public Patient updatePatientProfile(Long familyId, PatientProfileDto dto) {
        Patient patient = getPatientForFamily(familyId);
        patient.setFullName(dto.getFullName().trim());
        patient.setAge(dto.getAge());
        patient.setGender(dto.getGender());
        patient.setBloodGroup(dto.getBloodGroup());
        patient.setDischargeDate(dto.getDischargeDate());
        patient.setHospitalName(dto.getHospitalName());
        patient.setPrimaryCondition(dto.getPrimaryCondition());
        patient.setCareInstructions(dto.getCareInstructions());
        patient.setAllergies(dto.getAllergies());
        patient.setMobilityNotes(dto.getMobilityNotes());
        patient.setEmergencyContactName(dto.getEmergencyContactName());
        patient.setEmergencyContactPhone(dto.getEmergencyContactPhone());
        patient.setDoctorName(dto.getDoctorName());
        patient.setDoctorPhone(dto.getDoctorPhone());

        if (dto.getLinkedUserId() != null) {
            FamilyMember member = familyMemberRepository.findActiveMembership(familyId, dto.getLinkedUserId())
                    .orElseThrow(() -> new WorkspaceAccessException("Selected user does not belong to this workspace."));
            patient.setUser(member.getUser());
        }
        return patientRepository.save(patient);
    }

    @Transactional
    public Family updateWorkspaceSettings(Long familyId, WorkspaceSettingsDto dto) {
        Family family = familyRepository.findById(familyId)
                .orElseThrow(() -> new ResourceNotFoundException("Family workspace not found."));
        family.setFamilyName(dto.getFamilyName().trim());
        family.setCareSummary(dto.getCareSummary());
        family.setReminderMinutesBefore(dto.getReminderMinutesBefore());
        family.setOverdueGraceMinutes(dto.getOverdueGraceMinutes());
        family.setRequestEscalationMinutes(dto.getRequestEscalationMinutes());
        return familyRepository.save(family);
    }

    @Transactional(readOnly = true)
    public List<FamilyMember> getUserMemberships(Long userId) {
        return familyMemberRepository.findActiveMembershipsByUserId(userId);
    }

    private String generateUniqueInviteCode() {
        String code;
        do {
            code = InviteCodeGenerator.generateInviteCode();
        } while (familyRepository.existsByInviteCodeIgnoreCase(code));
        return code;
    }
}

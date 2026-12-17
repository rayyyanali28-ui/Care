package com.careweave.controller;

import com.careweave.dto.InviteMemberRequest;
import com.careweave.dto.PatientProfileDto;
import com.careweave.dto.WorkspaceSettingsDto;
import com.careweave.entity.Family;
import com.careweave.entity.FamilyMember;
import com.careweave.entity.Patient;
import com.careweave.entity.User;
import com.careweave.entity.enums.Role;
import com.careweave.exception.BusinessValidationException;
import com.careweave.security.WorkspaceSecurityService;
import com.careweave.service.AuthAndWorkspaceService;
import com.careweave.service.DashboardService;
import com.careweave.service.EmailInvitationService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalTime;

@Controller
@RequestMapping("/family")
@RequiredArgsConstructor
public class FamilyDashboardController {

    private final WorkspaceSecurityService securityService;
    private final DashboardService dashboardService;
    private final AuthAndWorkspaceService workspaceService;
    private final EmailInvitationService emailInvitationService;

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        FamilyMember membership = securityService.requireCaregiver(session);
        Family family = membership.getFamily();
        User currentUser = membership.getUser();

        DashboardService.FamilyDashboardData data = dashboardService.loadFamilyDashboard(family, currentUser);
        model.addAttribute("dashboard", data);
        model.addAttribute("greeting", buildGreeting(currentUser.getFullName()));
        return "family/dashboard";
    }

    @GetMapping("/patient")
    public String patientProfile(HttpSession session, Model model) {
        FamilyMember membership = securityService.requireCaregiver(session);
        Family family = membership.getFamily();
        Patient patient = workspaceService.getPatientForFamily(family.getId());

        PatientProfileDto dto = new PatientProfileDto();
        dto.setFullName(patient.getFullName());
        dto.setAge(patient.getAge());
        dto.setGender(patient.getGender());
        dto.setBloodGroup(patient.getBloodGroup());
        dto.setDischargeDate(patient.getDischargeDate());
        dto.setHospitalName(patient.getHospitalName());
        dto.setPrimaryCondition(patient.getPrimaryCondition());
        dto.setCareInstructions(patient.getCareInstructions());
        dto.setAllergies(patient.getAllergies());
        dto.setMobilityNotes(patient.getMobilityNotes());
        dto.setEmergencyContactName(patient.getEmergencyContactName());
        dto.setEmergencyContactPhone(patient.getEmergencyContactPhone());
        dto.setDoctorName(patient.getDoctorName());
        dto.setDoctorPhone(patient.getDoctorPhone());
        if (patient.getUser() != null) {
            dto.setLinkedUserId(patient.getUser().getId());
        }

        model.addAttribute("patient", patient);
        model.addAttribute("patientProfileDto", dto);
        model.addAttribute("familyMembers", workspaceService.getFamilyMembers(family.getId()));
        return "family/patient-profile";
    }

    @PostMapping("/patient")
    public String updatePatientProfile(@Valid @ModelAttribute("patientProfileDto") PatientProfileDto dto,
                                       BindingResult bindingResult,
                                       HttpSession session,
                                       Model model,
                                       RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireCaregiver(session);
        Family family = membership.getFamily();
        if (bindingResult.hasErrors()) {
            model.addAttribute("patient", workspaceService.getPatientForFamily(family.getId()));
            model.addAttribute("familyMembers", workspaceService.getFamilyMembers(family.getId()));
            return "family/patient-profile";
        }
        workspaceService.updatePatientProfile(family.getId(), dto);
        redirectAttributes.addFlashAttribute("successMessage", "Patient care profile updated.");
        return "redirect:/family/patient";
    }

    @GetMapping("/members")
    public String membersPage(HttpSession session, Model model) {
        FamilyMember membership = securityService.requireCaregiver(session);
        Family family = membership.getFamily();
        model.addAttribute("members", workspaceService.getFamilyMembers(family.getId()));
        model.addAttribute("invitations", workspaceService.getInvitations(family.getId()));
        model.addAttribute("inviteMemberRequest", new InviteMemberRequest());
        model.addAttribute("inviteRoles", new Role[]{Role.FAMILY_MEMBER, Role.FAMILY_ADMIN, Role.PATIENT});
        model.addAttribute("emailConfigured", emailInvitationService.isEmailConfigured());
        return "family/members";
    }

    @PostMapping("/members/invite")
    public String sendInvitation(@Valid @ModelAttribute("inviteMemberRequest") InviteMemberRequest form,
                                 BindingResult bindingResult,
                                 HttpSession session,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireFamilyAdmin(session);
        Family family = membership.getFamily();
        if (bindingResult.hasErrors()) {
            model.addAttribute("members", workspaceService.getFamilyMembers(family.getId()));
            model.addAttribute("invitations", workspaceService.getInvitations(family.getId()));
            model.addAttribute("inviteRoles", new Role[]{Role.FAMILY_MEMBER, Role.FAMILY_ADMIN, Role.PATIENT});
            model.addAttribute("emailConfigured", emailInvitationService.isEmailConfigured());
            return "family/members";
        }
        boolean sent = workspaceService.inviteMemberByEmail(family.getId(), membership.getUser(), form);
        if (sent) {
            redirectAttributes.addFlashAttribute("successMessage",
                    "Email invitation sent to " + form.getInvitedEmail() + ".");
        } else {
            redirectAttributes.addFlashAttribute("successMessage",
                    "Invitation recorded for " + form.getInvitedEmail()
                    + ". SMTP email is not configured — share code " + family.getInviteCode() + " directly.");
        }
        return "redirect:/family/members";
    }

    @PostMapping("/members/regenerate-code")
    public String regenerateCode(HttpSession session, RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireFamilyAdmin(session);
        String newCode = workspaceService.regenerateInviteCode(membership.getFamily().getId(), membership.getUser());
        redirectAttributes.addFlashAttribute("successMessage", "New family invitation code generated: " + newCode);
        return "redirect:/family/members";
    }

    @PostMapping("/members/{memberId}/deactivate")
    public String deactivateMember(@PathVariable Long memberId,
                                   HttpSession session,
                                   RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireFamilyAdmin(session);
        try {
            workspaceService.deactivateMember(membership.getFamily().getId(), memberId, membership.getUser());
            redirectAttributes.addFlashAttribute("successMessage", "Member access deactivated.");
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/family/members";
    }

    @PostMapping("/members/{memberId}/reactivate")
    public String reactivateMember(@PathVariable Long memberId,
                                   HttpSession session,
                                   RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireFamilyAdmin(session);
        workspaceService.reactivateMember(membership.getFamily().getId(), memberId);
        redirectAttributes.addFlashAttribute("successMessage", "Member access restored.");
        return "redirect:/family/members";
    }

    @PostMapping("/members/{memberId}/toggle-primary")
    public String togglePrimary(@PathVariable Long memberId,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireFamilyAdmin(session);
        workspaceService.togglePrimaryContact(membership.getFamily().getId(), memberId);
        redirectAttributes.addFlashAttribute("successMessage", "Primary contact setting updated.");
        return "redirect:/family/members";
    }

    @GetMapping("/settings")
    public String settingsPage(HttpSession session, Model model) {
        FamilyMember membership = securityService.requireCaregiver(session);
        Family family = membership.getFamily();
        WorkspaceSettingsDto dto = new WorkspaceSettingsDto();
        dto.setFamilyName(family.getFamilyName());
        dto.setCareSummary(family.getCareSummary());
        dto.setReminderMinutesBefore(family.getReminderMinutesBefore());
        dto.setOverdueGraceMinutes(family.getOverdueGraceMinutes());
        dto.setRequestEscalationMinutes(family.getRequestEscalationMinutes());
        model.addAttribute("settingsDto", dto);
        model.addAttribute("userWorkspaces", workspaceService.getUserMemberships(membership.getUser().getId()));
        return "family/settings";
    }

    @PostMapping("/settings")
    public String saveSettings(@Valid @ModelAttribute("settingsDto") WorkspaceSettingsDto dto,
                               BindingResult bindingResult,
                               HttpSession session,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireFamilyAdmin(session);
        if (bindingResult.hasErrors()) {
            model.addAttribute("userWorkspaces", workspaceService.getUserMemberships(membership.getUser().getId()));
            return "family/settings";
        }
        workspaceService.updateWorkspaceSettings(membership.getFamily().getId(), dto);
        redirectAttributes.addFlashAttribute("successMessage", "Workspace reminder and escalation settings saved.");
        return "redirect:/family/settings";
    }

    private String buildGreeting(String fullName) {
        int hour = LocalTime.now().getHour();
        String first = fullName.contains(" ") ? fullName.substring(0, fullName.indexOf(' ')) : fullName;
        if (hour < 12) return "Good morning, " + first;
        if (hour < 17) return "Good afternoon, " + first;
        return "Good evening, " + first;
    }
}

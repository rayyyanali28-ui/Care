package com.careweave.controller;

import com.careweave.dto.PatientRequestFormDto;
import com.careweave.entity.CareTask;
import com.careweave.entity.FamilyMember;
import com.careweave.entity.PatientRequest;
import com.careweave.entity.enums.RequestCategory;
import com.careweave.entity.enums.TaskStatus;
import com.careweave.exception.BusinessValidationException;
import com.careweave.security.WorkspaceSecurityService;
import com.careweave.service.*;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/patient")
@RequiredArgsConstructor
public class PatientController {

    private final WorkspaceSecurityService securityService;
    private final DashboardService dashboardService;
    private final CareTaskService careTaskService;
    private final PatientRequestService patientRequestService;
    private final AuthAndWorkspaceService workspaceService;
    private final AvailabilityService availabilityService;

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        FamilyMember membership = securityService.requirePatient(session);
        model.addAttribute("dashboard", dashboardService.loadPatientDashboard(membership.getFamily(), membership.getUser()));
        model.addAttribute("requestForm", new PatientRequestFormDto());
        return "patient/dashboard";
    }

    @GetMapping("/schedule")
    public String mySchedule(HttpSession session, Model model) {
        FamilyMember membership = securityService.requirePatient(session);
        Long familyId = membership.getFamily().getId();
        List<CareTask> todayTasks = careTaskService.getFilteredTasks(familyId, null, null, LocalDate.now())
                .stream()
                .filter(t -> t.getStatus() != TaskStatus.CANCELLED)
                .toList();
        model.addAttribute("tasks", todayTasks);
        model.addAttribute("patient", workspaceService.getPatientForFamily(familyId));
        return "patient/schedule";
    }

    @GetMapping("/request-help")
    public String requestHelpPage(HttpSession session, Model model) {
        FamilyMember membership = securityService.requirePatient(session);
        Long familyId = membership.getFamily().getId();
        model.addAttribute("requestForm", new PatientRequestFormDto());
        model.addAttribute("categories", RequestCategory.values());
        model.addAttribute("recentRequests", patientRequestService.getAllRequests(familyId));
        model.addAttribute("availableCaregivers", availabilityService.getAvailableCaregivers(familyId));
        return "patient/request-help";
    }

    @PostMapping("/requests/quick")
    public String submitQuickRequest(@RequestParam("category") RequestCategory category,
                                     @RequestParam(value = "details", required = false) String details,
                                     @RequestParam(value = "redirect", defaultValue = "/patient/dashboard") String redirect,
                                     HttpSession session,
                                     RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requirePatient(session);
        PatientRequestFormDto dto = new PatientRequestFormDto();
        dto.setCategory(category);
        dto.setDetails(details);

        PatientRequest created = patientRequestService.submitRequest(membership.getFamily(), membership.getUser(), dto);
        if (category == RequestCategory.EMERGENCY) {
            redirectAttributes.addFlashAttribute("emergencyConfirmation",
                    "All designated family caregivers have been alerted immediately. "
                    + "If this is a life-threatening emergency, please call local emergency services (112 / 911).");
        } else {
            String target = created.getRoutedCaregiver() != null
                    ? "Routed to " + created.getRoutedCaregiver().getFullName() + "."
                    : "Your family care team has been notified.";
            redirectAttributes.addFlashAttribute("successMessage",
                    "Your request for " + category.getDisplayName() + " has been sent. " + target);
        }
        return redirect.startsWith("/patient/") ? "redirect:" + redirect : "redirect:/patient/dashboard";
    }

    @PostMapping("/requests/custom")
    public String submitCustomRequest(@Valid @ModelAttribute("requestForm") PatientRequestFormDto form,
                                      BindingResult bindingResult,
                                      HttpSession session,
                                      Model model,
                                      RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requirePatient(session);
        Long familyId = membership.getFamily().getId();
        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", RequestCategory.values());
            model.addAttribute("recentRequests", patientRequestService.getAllRequests(familyId));
            model.addAttribute("availableCaregivers", availabilityService.getAvailableCaregivers(familyId));
            return "patient/request-help";
        }
        PatientRequest created = patientRequestService.submitRequest(membership.getFamily(), membership.getUser(), form);
        redirectAttributes.addFlashAttribute("successMessage",
                "Request sent (" + created.getCategory().getDisplayName() + "). Your family caregivers can see it now.");
        return "redirect:/patient/request-help";
    }

    @GetMapping("/care-history")
    public String careHistory(HttpSession session, Model model) {
        FamilyMember membership = securityService.requirePatient(session);
        Long familyId = membership.getFamily().getId();
        List<CareTask> completedTasks = careTaskService.getFilteredTasks(familyId, null, TaskStatus.COMPLETED, null);
        model.addAttribute("completedTasks", completedTasks);
        return "patient/care-history";
    }

    @PostMapping("/tasks/{id}/confirm")
    public String confirmCareReceived(@PathVariable Long id,
                                      @RequestParam(value = "redirect", defaultValue = "/patient/dashboard") String redirect,
                                      HttpSession session,
                                      RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requirePatient(session);
        try {
            careTaskService.confirmCareByPatient(membership.getFamily().getId(), id, membership.getUser());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Thank you! Your confirmation has been recorded for your family caregivers.");
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return redirect.startsWith("/patient/") ? "redirect:" + redirect : "redirect:/patient/dashboard";
    }

    @GetMapping("/profile")
    public String profile(HttpSession session, Model model) {
        FamilyMember membership = securityService.requirePatient(session);
        Long familyId = membership.getFamily().getId();
        model.addAttribute("patient", workspaceService.getPatientForFamily(familyId));
        model.addAttribute("caregivers", workspaceService.getActiveCaregivers(familyId));
        return "patient/profile";
    }
}

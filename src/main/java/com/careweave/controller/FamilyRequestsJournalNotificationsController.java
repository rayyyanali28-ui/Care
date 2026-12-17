package com.careweave.controller;

import com.careweave.dto.CareJournalFormDto;
import com.careweave.entity.FamilyMember;
import com.careweave.entity.enums.JournalEntryType;
import com.careweave.exception.BusinessValidationException;
import com.careweave.security.WorkspaceSecurityService;
import com.careweave.service.CareJournalService;
import com.careweave.service.NotificationService;
import com.careweave.service.PatientRequestService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/family")
@RequiredArgsConstructor
public class FamilyRequestsJournalNotificationsController {

    private final WorkspaceSecurityService securityService;
    private final PatientRequestService patientRequestService;
    private final CareJournalService careJournalService;
    private final NotificationService notificationService;

    @GetMapping("/requests")
    public String requestsPage(HttpSession session, Model model) {
        FamilyMember membership = securityService.requireCaregiver(session);
        model.addAttribute("requests", patientRequestService.getAllRequests(membership.getFamily().getId()));
        return "family/requests";
    }

    @PostMapping("/requests/{id}/accept")
    public String acceptRequest(@PathVariable Long id,
                                @RequestParam(value = "redirect", defaultValue = "/family/requests") String redirect,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireCaregiver(session);
        try {
            patientRequestService.acceptRequest(membership.getFamily().getId(), id, membership.getUser());
            redirectAttributes.addFlashAttribute("successMessage", "Request accepted. Patient has been notified.");
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return redirect.startsWith("/family/") ? "redirect:" + redirect : "redirect:/family/requests";
    }

    @PostMapping("/requests/{id}/resolve")
    public String resolveRequest(@PathVariable Long id,
                                 @RequestParam(value = "resolutionNotes", required = false) String notes,
                                 @RequestParam(value = "redirect", defaultValue = "/family/requests") String redirect,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireCaregiver(session);
        patientRequestService.resolveRequest(membership.getFamily().getId(), id, membership.getUser(), notes);
        redirectAttributes.addFlashAttribute("successMessage", "Patient request resolved and recorded in Care Journal.");
        return redirect.startsWith("/family/") ? "redirect:" + redirect : "redirect:/family/requests";
    }

    @GetMapping("/journal")
    public String journalPage(@RequestParam(value = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                              HttpSession session,
                              Model model) {
        FamilyMember membership = securityService.requireCaregiver(session);
        model.addAttribute("entries", careJournalService.getEntries(membership.getFamily().getId(), date));
        model.addAttribute("selectedDate", date);
        model.addAttribute("journalForm", new CareJournalFormDto());
        model.addAttribute("entryTypes", new JournalEntryType[]{
                JournalEntryType.DAILY_NOTE,
                JournalEntryType.MEAL,
                JournalEntryType.OBSERVATION,
                JournalEntryType.ASSISTANCE
        });
        return "family/journal";
    }

    @PostMapping("/journal")
    public String addJournalEntry(@Valid @ModelAttribute("journalForm") CareJournalFormDto form,
                                  BindingResult bindingResult,
                                  HttpSession session,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireCaregiver(session);
        if (bindingResult.hasErrors()) {
            model.addAttribute("entries", careJournalService.getEntries(membership.getFamily().getId(), null));
            model.addAttribute("entryTypes", new JournalEntryType[]{
                    JournalEntryType.DAILY_NOTE,
                    JournalEntryType.MEAL,
                    JournalEntryType.OBSERVATION,
                    JournalEntryType.ASSISTANCE
            });
            return "family/journal";
        }
        careJournalService.addEntry(membership.getFamily(), membership.getUser(), form, null);
        redirectAttributes.addFlashAttribute("successMessage", "Care journal entry added.");
        return "redirect:/family/journal";
    }

    @GetMapping("/notifications")
    public String notificationsPage(HttpSession session, Model model) {
        FamilyMember membership = securityService.requireCaregiver(session);
        model.addAttribute("notifications",
                notificationService.getAllForUser(membership.getFamily().getId(), membership.getUser().getId()));
        return "family/notifications";
    }

    @PostMapping("/notifications/{id}/read")
    public String markNotificationRead(@PathVariable Long id, HttpSession session) {
        FamilyMember membership = securityService.requireCaregiver(session);
        notificationService.markAsRead(membership.getFamily().getId(), membership.getUser().getId(), id);
        return "redirect:/family/notifications";
    }

    @PostMapping("/notifications/read-all")
    public String markAllNotificationsRead(HttpSession session, RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireCaregiver(session);
        notificationService.markAllRead(membership.getFamily().getId(), membership.getUser().getId());
        redirectAttributes.addFlashAttribute("successMessage", "All notifications marked as read.");
        return "redirect:/family/notifications";
    }
}

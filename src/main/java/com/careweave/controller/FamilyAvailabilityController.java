package com.careweave.controller;

import com.careweave.dto.AvailabilitySlotDto;
import com.careweave.dto.AvailabilityUpdateDto;
import com.careweave.entity.Availability;
import com.careweave.entity.FamilyMember;
import com.careweave.entity.enums.AvailabilityStatus;
import com.careweave.exception.BusinessValidationException;
import com.careweave.security.WorkspaceSecurityService;
import com.careweave.service.AvailabilityService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;

@Controller
@RequestMapping("/family/availability")
@RequiredArgsConstructor
public class FamilyAvailabilityController {

    private final WorkspaceSecurityService securityService;
    private final AvailabilityService availabilityService;

    @GetMapping
    public String availabilityPage(HttpSession session, Model model) {
        FamilyMember membership = securityService.requireCaregiver(session);
        Long familyId = membership.getFamily().getId();

        Availability myAvailability = availabilityService.getOrCreateAvailability(membership.getFamily(), membership.getUser());
        AvailabilityUpdateDto updateDto = new AvailabilityUpdateDto();
        updateDto.setStatus(myAvailability.getStatus());
        updateDto.setStatusNote(myAvailability.getStatusNote());

        model.addAttribute("myAvailability", myAvailability);
        model.addAttribute("availabilityDto", updateDto);
        model.addAttribute("slotDto", new AvailabilitySlotDto());
        model.addAttribute("familyAvailability", availabilityService.getFamilyAvailability(familyId));
        model.addAttribute("familySlots", availabilityService.getFamilySlots(familyId));
        model.addAttribute("mySlots", availabilityService.getMySlots(familyId, membership.getUser().getId()));
        model.addAttribute("statuses", AvailabilityStatus.values());
        model.addAttribute("daysOfWeek", DayOfWeek.values());
        return "family/availability";
    }

    @PostMapping("/status")
    public String updateStatus(@Valid @ModelAttribute("availabilityDto") AvailabilityUpdateDto dto,
                               BindingResult bindingResult,
                               @RequestParam(value = "redirect", defaultValue = "/family/availability") String redirect,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireCaregiver(session);
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please choose a valid availability status.");
            return "redirect:/family/availability";
        }
        availabilityService.updateMyAvailability(membership.getFamily(), membership.getUser(), dto);
        redirectAttributes.addFlashAttribute("successMessage",
                "Availability updated to " + dto.getStatus().getDisplayName() + ".");
        return redirect.startsWith("/family/") ? "redirect:" + redirect : "redirect:/family/availability";
    }

    @PostMapping("/slots")
    public String addSlot(@Valid @ModelAttribute("slotDto") AvailabilitySlotDto slotDto,
                          BindingResult bindingResult,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireCaregiver(session);
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please complete all recurring window fields.");
            return "redirect:/family/availability";
        }
        try {
            availabilityService.addRecurringSlot(membership.getFamily(), membership.getUser(), slotDto);
            redirectAttributes.addFlashAttribute("successMessage", "Recurring availability window added.");
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/family/availability";
    }

    @PostMapping("/slots/{slotId}/delete")
    public String deleteSlot(@PathVariable Long slotId,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireCaregiver(session);
        availabilityService.removeRecurringSlot(membership.getFamily().getId(), slotId, membership.getUser());
        redirectAttributes.addFlashAttribute("successMessage", "Availability window removed.");
        return "redirect:/family/availability";
    }
}

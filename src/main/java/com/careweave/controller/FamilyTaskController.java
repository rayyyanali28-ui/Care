package com.careweave.controller;

import com.careweave.dto.CareTaskFormDto;
import com.careweave.dto.CompleteTaskDto;
import com.careweave.entity.CareTask;
import com.careweave.entity.FamilyMember;
import com.careweave.entity.enums.TaskCategory;
import com.careweave.entity.enums.TaskPriority;
import com.careweave.entity.enums.TaskStatus;
import com.careweave.exception.BusinessValidationException;
import com.careweave.security.WorkspaceSecurityService;
import com.careweave.service.AuthAndWorkspaceService;
import com.careweave.service.AvailabilityService;
import com.careweave.service.CareTaskService;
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
@RequestMapping("/family/tasks")
@RequiredArgsConstructor
public class FamilyTaskController {

    private final WorkspaceSecurityService securityService;
    private final CareTaskService careTaskService;
    private final AvailabilityService availabilityService;
    private final AuthAndWorkspaceService workspaceService;

    @GetMapping
    public String listTasks(@RequestParam(value = "category", required = false) TaskCategory category,
                            @RequestParam(value = "status", required = false) TaskStatus status,
                            @RequestParam(value = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                            HttpSession session,
                            Model model) {
        FamilyMember membership = securityService.requireCaregiver(session);
        Long familyId = membership.getFamily().getId();

        model.addAttribute("tasks", careTaskService.getFilteredTasks(familyId, category, status, date));
        model.addAttribute("selectedCategory", category);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedDate", date);
        model.addAttribute("categories", TaskCategory.values());
        model.addAttribute("statuses", TaskStatus.values());
        model.addAttribute("caregivers", workspaceService.getActiveCaregivers(familyId));
        model.addAttribute("availableCaregivers", availabilityService.getAvailableCaregivers(familyId));
        model.addAttribute("familyAvailability", availabilityService.getFamilyAvailability(familyId));
        return "family/tasks";
    }

    @GetMapping("/create")
    public String createForm(HttpSession session, Model model) {
        FamilyMember membership = securityService.requireCaregiver(session);
        populateFormModel(membership.getFamily().getId(), model);
        model.addAttribute("taskForm", new CareTaskFormDto());
        return "family/task-form";
    }

    @PostMapping("/create")
    public String createTask(@Valid @ModelAttribute("taskForm") CareTaskFormDto form,
                             BindingResult bindingResult,
                             HttpSession session,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireCaregiver(session);
        Long familyId = membership.getFamily().getId();
        if (bindingResult.hasErrors()) {
            populateFormModel(familyId, model);
            return "family/task-form";
        }
        try {
            CareTask created = careTaskService.createTask(familyId, membership.getUser(), form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Care task \"" + created.getTitle() + "\" created successfully.");
            return "redirect:/family/tasks/" + created.getId();
        } catch (BusinessValidationException ex) {
            model.addAttribute("availabilityWarning", ex.getMessage());
            populateFormModel(familyId, model);
            return "family/task-form";
        }
    }

    @GetMapping("/{id}")
    public String taskDetail(@PathVariable Long id, HttpSession session, Model model) {
        FamilyMember membership = securityService.requireCaregiver(session);
        Long familyId = membership.getFamily().getId();
        CareTask task = careTaskService.getTaskDetail(familyId, id);

        model.addAttribute("task", task);
        model.addAttribute("history", careTaskService.getTaskHistory(familyId, id));
        model.addAttribute("completeDto", new CompleteTaskDto());
        model.addAttribute("caregivers", workspaceService.getActiveCaregivers(familyId));
        model.addAttribute("familyAvailability", availabilityService.getFamilyAvailability(familyId));
        return "family/task-detail";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, HttpSession session, Model model) {
        FamilyMember membership = securityService.requireCaregiver(session);
        Long familyId = membership.getFamily().getId();
        CareTask task = careTaskService.getTaskDetail(familyId, id);

        CareTaskFormDto dto = new CareTaskFormDto();
        dto.setId(task.getId());
        dto.setTitle(task.getTitle());
        dto.setDescription(task.getDescription());
        dto.setCategory(task.getCategory());
        dto.setPriority(task.getPriority());
        dto.setCriticalTask(task.isCriticalTask());
        dto.setScheduledDate(task.getScheduledDate());
        dto.setScheduledTime(task.getScheduledTime());
        if (task.getAssignedCaregiver() != null) {
            dto.setAssignedCaregiverId(task.getAssignedCaregiver().getId());
        }

        populateFormModel(familyId, model);
        model.addAttribute("taskForm", dto);
        model.addAttribute("isEdit", true);
        return "family/task-form";
    }

    @PostMapping("/{id}/edit")
    public String updateTask(@PathVariable Long id,
                             @Valid @ModelAttribute("taskForm") CareTaskFormDto form,
                             BindingResult bindingResult,
                             HttpSession session,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireCaregiver(session);
        Long familyId = membership.getFamily().getId();
        form.setId(id);
        if (bindingResult.hasErrors()) {
            populateFormModel(familyId, model);
            model.addAttribute("isEdit", true);
            return "family/task-form";
        }
        try {
            careTaskService.updateTask(familyId, id, membership.getUser(), form);
            redirectAttributes.addFlashAttribute("successMessage", "Care task updated.");
            return "redirect:/family/tasks/" + id;
        } catch (BusinessValidationException ex) {
            model.addAttribute("availabilityWarning", ex.getMessage());
            populateFormModel(familyId, model);
            model.addAttribute("isEdit", true);
            return "family/task-form";
        }
    }

    @PostMapping("/{id}/claim")
    public String claimTask(@PathVariable Long id,
                            @RequestParam(value = "redirect", defaultValue = "/family/tasks") String redirect,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireCaregiver(session);
        try {
            careTaskService.claimTask(membership.getFamily().getId(), id, membership.getUser());
            redirectAttributes.addFlashAttribute("successMessage", "You claimed responsibility for this task.");
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + safeRedirect(redirect);
    }

    @PostMapping("/{id}/start")
    public String startTask(@PathVariable Long id,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireCaregiver(session);
        careTaskService.startTask(membership.getFamily().getId(), id, membership.getUser());
        redirectAttributes.addFlashAttribute("successMessage", "Task marked In Progress.");
        return "redirect:/family/tasks/" + id;
    }

    @PostMapping("/{id}/complete")
    public String completeTask(@PathVariable Long id,
                               @ModelAttribute CompleteTaskDto completeDto,
                               @RequestParam(value = "redirect", defaultValue = "/family/tasks") String redirect,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireCaregiver(session);
        try {
            careTaskService.completeTask(membership.getFamily().getId(), id, membership.getUser(), completeDto);
            redirectAttributes.addFlashAttribute("successMessage", "Care task completed and logged to Care Journal.");
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + safeRedirect(redirect);
    }

    @PostMapping("/{id}/reassign")
    public String reassignTask(@PathVariable Long id,
                               @RequestParam("caregiverId") Long caregiverId,
                               @RequestParam(value = "confirmUnavailable", defaultValue = "false") boolean confirmUnavailable,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireCaregiver(session);
        try {
            careTaskService.reassignTask(membership.getFamily().getId(), id, caregiverId, membership.getUser(), confirmUnavailable);
            redirectAttributes.addFlashAttribute("successMessage", "Task reassigned.");
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/family/tasks/" + id;
    }

    @PostMapping("/{id}/cancel")
    public String cancelTask(@PathVariable Long id,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        FamilyMember membership = securityService.requireCaregiver(session);
        careTaskService.cancelOrDeleteTask(membership.getFamily().getId(), id, membership.getUser());
        redirectAttributes.addFlashAttribute("successMessage", "Task cancelled.");
        return "redirect:/family/tasks";
    }

    private void populateFormModel(Long familyId, Model model) {
        model.addAttribute("categories", TaskCategory.values());
        model.addAttribute("priorities", TaskPriority.values());
        model.addAttribute("familyAvailability", availabilityService.getFamilyAvailability(familyId));
        model.addAttribute("suggestedCaregivers", availabilityService.getAvailableCaregivers(familyId));
    }

    private String safeRedirect(String redirect) {
        if (redirect != null && redirect.startsWith("/family/")) {
            return redirect;
        }
        return "/family/tasks";
    }
}

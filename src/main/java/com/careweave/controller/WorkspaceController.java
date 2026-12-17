package com.careweave.controller;

import com.careweave.dto.CreateWorkspaceRequest;
import com.careweave.dto.JoinFamilyRequest;
import com.careweave.entity.Family;
import com.careweave.entity.User;
import com.careweave.entity.enums.Role;
import com.careweave.exception.BusinessValidationException;
import com.careweave.security.RoleBasedAuthenticationSuccessHandler;
import com.careweave.security.WorkspaceSecurityService;
import com.careweave.service.AuthAndWorkspaceService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/workspace")
@RequiredArgsConstructor
public class WorkspaceController {

    private final WorkspaceSecurityService securityService;
    private final AuthAndWorkspaceService authAndWorkspaceService;

    @GetMapping("/setup")
    public String setupPage(Model model) {
        User user = securityService.getCurrentUser();
        model.addAttribute("currentUser", user);
        model.addAttribute("createWorkspaceRequest", new CreateWorkspaceRequest());
        model.addAttribute("joinFamilyRequest", new JoinFamilyRequest());
        model.addAttribute("memberships", authAndWorkspaceService.getUserMemberships(user.getId()));
        return "auth/workspace-setup";
    }

    @PostMapping("/create")
    public String createWorkspace(@Valid @ModelAttribute("createWorkspaceRequest") CreateWorkspaceRequest form,
                                  BindingResult bindingResult,
                                  HttpSession session,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        User user = securityService.getCurrentUser();
        if (bindingResult.hasErrors()) {
            model.addAttribute("currentUser", user);
            model.addAttribute("joinFamilyRequest", new JoinFamilyRequest());
            model.addAttribute("memberships", authAndWorkspaceService.getUserMemberships(user.getId()));
            return "auth/workspace-setup";
        }
        try {
            Family family = authAndWorkspaceService.createWorkspace(user, form);
            session.setAttribute(RoleBasedAuthenticationSuccessHandler.SESSION_FAMILY_ID, family.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Workspace \"" + family.getFamilyName() + "\" created! Invite code: " + family.getInviteCode());
            return "redirect:/family/dashboard";
        } catch (BusinessValidationException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("currentUser", user);
            model.addAttribute("joinFamilyRequest", new JoinFamilyRequest());
            model.addAttribute("memberships", authAndWorkspaceService.getUserMemberships(user.getId()));
            return "auth/workspace-setup";
        }
    }

    @PostMapping("/join")
    public String joinWorkspace(@Valid @ModelAttribute("joinFamilyRequest") JoinFamilyRequest form,
                                BindingResult bindingResult,
                                HttpSession session,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        User user = securityService.getCurrentUser();
        if (bindingResult.hasErrors()) {
            model.addAttribute("currentUser", user);
            model.addAttribute("createWorkspaceRequest", new CreateWorkspaceRequest());
            model.addAttribute("memberships", authAndWorkspaceService.getUserMemberships(user.getId()));
            return "auth/workspace-setup";
        }
        try {
            Family family = authAndWorkspaceService.joinFamilyByInviteCode(user, form);
            session.setAttribute(RoleBasedAuthenticationSuccessHandler.SESSION_FAMILY_ID, family.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Joined " + family.getFamilyName() + " successfully.");
            return user.getRole() == Role.PATIENT ? "redirect:/patient/dashboard" : "redirect:/family/dashboard";
        } catch (BusinessValidationException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("currentUser", user);
            model.addAttribute("createWorkspaceRequest", new CreateWorkspaceRequest());
            model.addAttribute("memberships", authAndWorkspaceService.getUserMemberships(user.getId()));
            return "auth/workspace-setup";
        }
    }

    @PostMapping("/switch")
    public String switchWorkspace(@RequestParam("familyId") Long familyId, HttpSession session) {
        securityService.switchActiveFamily(familyId, session);
        User user = securityService.getCurrentUser();
        return user.getRole() == Role.PATIENT ? "redirect:/patient/dashboard" : "redirect:/family/dashboard";
    }
}

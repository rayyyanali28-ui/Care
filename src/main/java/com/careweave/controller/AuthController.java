package com.careweave.controller;

import com.careweave.dto.JoinFamilyRequest;
import com.careweave.dto.RegisterRequest;
import com.careweave.entity.Family;
import com.careweave.entity.User;
import com.careweave.entity.enums.Role;
import com.careweave.exception.BusinessValidationException;
import com.careweave.security.CareWeaveUserDetails;
import com.careweave.security.RoleBasedAuthenticationSuccessHandler;
import com.careweave.security.WorkspaceSecurityService;
import com.careweave.service.AuthAndWorkspaceService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final AuthAndWorkspaceService authAndWorkspaceService;
    private final WorkspaceSecurityService securityService;

    @GetMapping("/login")
    public String loginPage(Authentication authentication,
                            @RequestParam(value = "error", required = false) String error,
                            @RequestParam(value = "logout", required = false) String logout,
                            Model model) {
        if (authentication != null && authentication.getPrincipal() instanceof CareWeaveUserDetails details) {
            return details.getRole() == Role.PATIENT ? "redirect:/patient/dashboard" : "redirect:/family/dashboard";
        }
        if (error != null) {
            model.addAttribute("loginError", "Invalid email or password. Please check your credentials and try again.");
        }
        if (logout != null) {
            model.addAttribute("logoutSuccess", "You have been securely signed out of CareWeave.");
        }
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(@RequestParam(value = "code", required = false) String inviteCode, Model model) {
        RegisterRequest form = new RegisterRequest();
        if (inviteCode != null && !inviteCode.isBlank()) {
            form.setWorkspaceMode("JOIN");
            form.setInviteCode(inviteCode.trim().toUpperCase());
            form.setRole(Role.FAMILY_MEMBER);
        }
        model.addAttribute("registerRequest", form);
        model.addAttribute("roles", Role.values());
        return "auth/register";
    }

    @PostMapping("/register")
    public String processRegister(@Valid @ModelAttribute("registerRequest") RegisterRequest form,
                                  BindingResult bindingResult,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        model.addAttribute("roles", Role.values());
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }
        try {
            authAndWorkspaceService.registerUser(form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account created successfully! Please sign in with your email and password.");
            return "redirect:/login";
        } catch (BusinessValidationException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/join-family")
    public String joinFamilyPage(@RequestParam(value = "code", required = false) String code,
                                 Authentication authentication,
                                 Model model) {
        JoinFamilyRequest form = new JoinFamilyRequest();
        if (code != null && !code.isBlank()) {
            form.setInviteCode(code.trim().toUpperCase());
        }
        model.addAttribute("joinFamilyRequest", form);
        model.addAttribute("isAuthenticated", authentication != null && authentication.getPrincipal() instanceof CareWeaveUserDetails);
        return "auth/join-family";
    }

    @PostMapping("/join-family")
    public String processJoinFamily(@Valid @ModelAttribute("joinFamilyRequest") JoinFamilyRequest form,
                                    BindingResult bindingResult,
                                    Authentication authentication,
                                    HttpSession session,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {
        boolean isAuthenticated = authentication != null && authentication.getPrincipal() instanceof CareWeaveUserDetails;
        model.addAttribute("isAuthenticated", isAuthenticated);

        if (bindingResult.hasErrors()) {
            return "auth/join-family";
        }

        if (!isAuthenticated) {
            return "redirect:/register?code=" + form.getInviteCode().trim().toUpperCase();
        }

        try {
            User user = securityService.getCurrentUser();
            Family family = authAndWorkspaceService.joinFamilyByInviteCode(user, form);
            session.setAttribute(RoleBasedAuthenticationSuccessHandler.SESSION_FAMILY_ID, family.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Welcome to " + family.getFamilyName() + "!");
            return user.getRole() == Role.PATIENT ? "redirect:/patient/dashboard" : "redirect:/family/dashboard";
        } catch (BusinessValidationException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/join-family";
        }
    }
}

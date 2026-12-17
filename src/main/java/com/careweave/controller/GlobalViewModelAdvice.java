package com.careweave.controller;

import com.careweave.entity.FamilyMember;
import com.careweave.entity.User;
import com.careweave.security.CareWeaveUserDetails;
import com.careweave.security.WorkspaceSecurityService;
import com.careweave.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(basePackages = "com.careweave.controller")
@RequiredArgsConstructor
public class GlobalViewModelAdvice {

    private final WorkspaceSecurityService securityService;
    private final NotificationService notificationService;

    @ModelAttribute
    public void populateCommonAttributes(Authentication authentication,
                                         HttpServletRequest request,
                                         HttpSession session,
                                         Model model) {
        model.addAttribute("currentPath", request.getRequestURI());
        if (authentication == null || !(authentication.getPrincipal() instanceof CareWeaveUserDetails)) {
            return;
        }
        try {
            User user = securityService.getCurrentUser();
            model.addAttribute("currentUser", user);
            if (securityService.hasActiveWorkspace(user)) {
                FamilyMember membership = securityService.getCurrentMembership(session);
                model.addAttribute("activeMembership", membership);
                model.addAttribute("activeFamily", membership.getFamily());
                model.addAttribute("unreadNotificationCount",
                        notificationService.getUnreadCount(membership.getFamily().getId(), user.getId()));
            }
        } catch (Exception ignored) {
            // Public/workspace setup pages can render without active membership
        }
    }
}

package com.careweave.security;

import com.careweave.entity.FamilyMember;
import com.careweave.entity.enums.Role;
import com.careweave.repository.FamilyMemberRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class RoleBasedAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    public static final String SESSION_FAMILY_ID = "CAREWEAVE_ACTIVE_FAMILY_ID";
    private final FamilyMemberRepository familyMemberRepository;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        CareWeaveUserDetails principal = (CareWeaveUserDetails) authentication.getPrincipal();
        List<FamilyMember> memberships = familyMemberRepository.findActiveMembershipsByUserId(principal.getUserId());

        if (memberships.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/workspace/setup");
            return;
        }

        FamilyMember primary = memberships.get(0);
        request.getSession().setAttribute(SESSION_FAMILY_ID, primary.getFamily().getId());

        if (principal.getRole() == Role.PATIENT || primary.getMemberRole() == Role.PATIENT) {
            response.sendRedirect(request.getContextPath() + "/patient/dashboard");
        } else {
            response.sendRedirect(request.getContextPath() + "/family/dashboard");
        }
    }
}

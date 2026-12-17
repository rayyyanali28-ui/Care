package com.careweave.security;

import com.careweave.entity.Family;
import com.careweave.entity.FamilyMember;
import com.careweave.entity.User;
import com.careweave.entity.enums.Role;
import com.careweave.exception.ResourceNotFoundException;
import com.careweave.exception.WorkspaceAccessException;
import com.careweave.repository.FamilyMemberRepository;
import com.careweave.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WorkspaceSecurityService {

    private final UserRepository userRepository;
    private final FamilyMemberRepository familyMemberRepository;

    @Transactional(readOnly = true)
    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CareWeaveUserDetails details)) {
            throw new WorkspaceAccessException("Authentication is required to access this resource.");
        }
        return userRepository.findById(details.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user record not found."));
    }

    @Transactional(readOnly = true)
    public FamilyMember getCurrentMembership(HttpSession session) {
        User user = getCurrentUser();
        Object sessionFamilyObj = session != null ? session.getAttribute(RoleBasedAuthenticationSuccessHandler.SESSION_FAMILY_ID) : null;
        if (sessionFamilyObj instanceof Long familyId) {
            var match = familyMemberRepository.findActiveMembership(familyId, user.getId());
            if (match.isPresent()) {
                return match.get();
            }
        }
        List<FamilyMember> memberships = familyMemberRepository.findActiveMembershipsByUserId(user.getId());
        if (memberships.isEmpty()) {
            throw new WorkspaceAccessException("You are not currently assigned to a family workspace.");
        }
        FamilyMember active = memberships.get(0);
        if (session != null) {
            session.setAttribute(RoleBasedAuthenticationSuccessHandler.SESSION_FAMILY_ID, active.getFamily().getId());
        }
        return active;
    }

    @Transactional(readOnly = true)
    public boolean hasActiveWorkspace(User user) {
        return !familyMemberRepository.findActiveMembershipsByUserId(user.getId()).isEmpty();
    }

    @Transactional(readOnly = true)
    public Family getActiveFamily(HttpSession session) {
        return getCurrentMembership(session).getFamily();
    }

    @Transactional(readOnly = true)
    public FamilyMember requireMembership(Long familyId, Long userId) {
        return familyMemberRepository.findActiveMembership(familyId, userId)
                .orElseThrow(() -> new WorkspaceAccessException("Access denied: You do not belong to this family workspace."));
    }

    @Transactional(readOnly = true)
    public FamilyMember requireCaregiver(HttpSession session) {
        FamilyMember membership = getCurrentMembership(session);
        if (membership.getMemberRole() != Role.FAMILY_ADMIN && membership.getMemberRole() != Role.FAMILY_MEMBER) {
            throw new WorkspaceAccessException("Access denied: Caregiver permissions are required.");
        }
        return membership;
    }

    @Transactional(readOnly = true)
    public FamilyMember requireFamilyAdmin(HttpSession session) {
        FamilyMember membership = getCurrentMembership(session);
        if (membership.getMemberRole() != Role.FAMILY_ADMIN) {
            throw new WorkspaceAccessException("Access denied: Family Admin permissions are required.");
        }
        return membership;
    }

    @Transactional(readOnly = true)
    public FamilyMember requirePatient(HttpSession session) {
        FamilyMember membership = getCurrentMembership(session);
        if (membership.getMemberRole() != Role.PATIENT) {
            throw new WorkspaceAccessException("Access denied: Patient role is required.");
        }
        return membership;
    }

    public void switchActiveFamily(Long familyId, HttpSession session) {
        User user = getCurrentUser();
        requireMembership(familyId, user.getId());
        session.setAttribute(RoleBasedAuthenticationSuccessHandler.SESSION_FAMILY_ID, familyId);
    }
}

package com.careweave.dto;

import com.careweave.entity.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InviteMemberRequest {

    @NotBlank(message = "Email address is required")
    @Email(message = "Please enter a valid email")
    private String invitedEmail;

    @NotNull(message = "Role is required")
    private Role invitedRole = Role.FAMILY_MEMBER;

    @Size(max = 80)
    private String relationshipLabel;
}

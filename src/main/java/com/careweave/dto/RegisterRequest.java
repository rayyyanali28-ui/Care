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
public class RegisterRequest {

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
    private String fullName;

    @NotBlank(message = "Email address is required")
    @Email(message = "Please enter a valid email address")
    @Size(max = 160)
    private String email;

    @Size(max = 30, message = "Phone number is too long")
    private String phoneNumber;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 72, message = "Password must be at least 8 characters")
    private String password;

    @NotBlank(message = "Please confirm your password")
    private String confirmPassword;

    @NotNull(message = "Please select your role")
    private Role role = Role.FAMILY_ADMIN;

    // Optional workspace setup during registration
    private String workspaceMode = "CREATE"; // CREATE or JOIN

    @Size(max = 150)
    private String familyName;

    @Size(max = 120)
    private String patientName;

    @Size(max = 200)
    private String primaryCondition;

    @Size(max = 20)
    private String inviteCode;

    @Size(max = 80)
    private String relationshipLabel;
}

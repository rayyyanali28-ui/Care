package com.careweave.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class JoinFamilyRequest {

    @NotBlank(message = "Invitation code is required")
    @Size(min = 4, max = 20, message = "Invalid invitation code format")
    private String inviteCode;

    @Size(max = 80, message = "Relationship label is too long")
    private String relationshipLabel;
}

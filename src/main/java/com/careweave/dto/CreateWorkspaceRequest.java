package com.careweave.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateWorkspaceRequest {

    @NotBlank(message = "Family workspace name is required")
    @Size(min = 2, max = 150)
    private String familyName;

    @NotBlank(message = "Patient full name is required")
    @Size(min = 2, max = 120)
    private String patientName;

    @Size(max = 200)
    private String primaryCondition;

    @Size(max = 1000)
    private String careSummary;
}

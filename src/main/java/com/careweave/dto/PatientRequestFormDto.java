package com.careweave.dto;

import com.careweave.entity.enums.RequestCategory;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PatientRequestFormDto {

    @NotNull(message = "Request category is required")
    private RequestCategory category = RequestCategory.WATER;

    @Size(max = 1000, message = "Details are too long")
    private String details;
}

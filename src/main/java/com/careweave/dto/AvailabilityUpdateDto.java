package com.careweave.dto;

import com.careweave.entity.enums.AvailabilityStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AvailabilityUpdateDto {

    @NotNull(message = "Availability status is required")
    private AvailabilityStatus status = AvailabilityStatus.AVAILABLE;

    @Size(max = 255)
    private String statusNote;
}

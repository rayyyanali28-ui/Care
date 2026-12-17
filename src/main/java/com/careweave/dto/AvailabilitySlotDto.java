package com.careweave.dto;

import com.careweave.entity.enums.AvailabilityStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.DayOfWeek;
import java.time.LocalTime;

@Getter
@Setter
public class AvailabilitySlotDto {

    @NotNull(message = "Day of week is required")
    private DayOfWeek dayOfWeek = DayOfWeek.MONDAY;

    @NotNull(message = "Start time is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime startTime = LocalTime.of(8, 0);

    @NotNull(message = "End time is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime endTime = LocalTime.of(12, 0);

    @NotNull(message = "Slot status is required")
    private AvailabilityStatus slotStatus = AvailabilityStatus.AVAILABLE;

    @Size(max = 100)
    private String label;
}

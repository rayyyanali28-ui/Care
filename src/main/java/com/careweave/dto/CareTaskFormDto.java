package com.careweave.dto;

import com.careweave.entity.enums.TaskCategory;
import com.careweave.entity.enums.TaskPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class CareTaskFormDto {

    private Long id;

    @NotBlank(message = "Task title is required")
    @Size(min = 2, max = 180, message = "Title must be between 2 and 180 characters")
    private String title;

    @Size(max = 2000, message = "Description is too long")
    private String description;

    @NotNull(message = "Category is required")
    private TaskCategory category = TaskCategory.MEDICATION;

    @NotNull(message = "Priority is required")
    private TaskPriority priority = TaskPriority.MEDIUM;

    private boolean criticalTask = false;

    @NotNull(message = "Scheduled date is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate scheduledDate = LocalDate.now();

    @NotNull(message = "Scheduled time is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime scheduledTime = LocalTime.of(9, 0);

    private Long assignedCaregiverId;

    private boolean confirmUnavailableAssignment = false;
}

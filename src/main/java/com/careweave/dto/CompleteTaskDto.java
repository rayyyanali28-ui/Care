package com.careweave.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CompleteTaskDto {

    @Size(max = 1500, message = "Completion notes are too long")
    private String completionNotes;

    private boolean confirmCompleted = true;
}

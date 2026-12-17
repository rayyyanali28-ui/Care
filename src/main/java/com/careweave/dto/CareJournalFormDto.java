package com.careweave.dto;

import com.careweave.entity.enums.JournalEntryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Getter
@Setter
public class CareJournalFormDto {

    @NotNull(message = "Entry type is required")
    private JournalEntryType entryType = JournalEntryType.DAILY_NOTE;

    @Size(max = 180)
    private String title;

    @NotBlank(message = "Care note content is required")
    @Size(min = 3, max = 3000, message = "Entry must be between 3 and 3000 characters")
    private String content;

    @NotNull(message = "Date is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate entryDate = LocalDate.now();
}

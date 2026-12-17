package com.careweave.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Getter
@Setter
public class PatientProfileDto {

    @NotBlank(message = "Patient full name is required")
    @Size(max = 120)
    private String fullName;

    @Min(value = 0, message = "Age cannot be negative")
    @Max(value = 130, message = "Please enter a valid age")
    private Integer age;

    @Size(max = 30)
    private String gender;

    @Size(max = 10)
    private String bloodGroup;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dischargeDate;

    @Size(max = 160)
    private String hospitalName;

    @Size(max = 200)
    private String primaryCondition;

    @Size(max = 4000)
    private String careInstructions;

    @Size(max = 2000)
    private String allergies;

    @Size(max = 2000)
    private String mobilityNotes;

    @Size(max = 120)
    private String emergencyContactName;

    @Size(max = 30)
    private String emergencyContactPhone;

    @Size(max = 120)
    private String doctorName;

    @Size(max = 30)
    private String doctorPhone;

    private Long linkedUserId;
}

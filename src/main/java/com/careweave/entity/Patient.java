package com.careweave.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "patients",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_patients_family", columnNames = "family_id")
        },
        indexes = {
                @Index(name = "idx_patients_family_id", columnList = "family_id"),
                @Index(name = "idx_patients_user_id", columnList = "user_id")
        })
public class Patient extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "family_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_patients_family"))
    private Family family;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id",
            foreignKey = @ForeignKey(name = "fk_patients_user"))
    private User user;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "age")
    private Integer age;

    @Column(name = "gender", length = 30)
    private String gender;

    @Column(name = "blood_group", length = 10)
    private String bloodGroup;

    @Column(name = "discharge_date")
    private LocalDate dischargeDate;

    @Column(name = "hospital_name", length = 160)
    private String hospitalName;

    @Column(name = "primary_condition", length = 200)
    private String primaryCondition;

    @Column(name = "care_instructions", columnDefinition = "TEXT")
    private String careInstructions;

    @Column(name = "allergies", columnDefinition = "TEXT")
    private String allergies;

    @Column(name = "mobility_notes", columnDefinition = "TEXT")
    private String mobilityNotes;

    @Column(name = "emergency_contact_name", length = 120)
    private String emergencyContactName;

    @Column(name = "emergency_contact_phone", length = 30)
    private String emergencyContactPhone;

    @Column(name = "doctor_name", length = 120)
    private String doctorName;

    @Column(name = "doctor_phone", length = 30)
    private String doctorPhone;
}

package com.careweave.entity;

import com.careweave.entity.enums.JournalEntryType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "care_journal",
        indexes = {
                @Index(name = "idx_cj_family_date", columnList = "family_id, entry_date"),
                @Index(name = "idx_cj_patient", columnList = "patient_id")
        })
public class CareJournalEntry extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "family_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_cj_family"))
    private Family family;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_cj_patient"))
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_user_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_cj_author"))
    private User author;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 30)
    private JournalEntryType entryType;

    @Column(name = "title", length = 180)
    private String title;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "related_task_id",
            foreignKey = @ForeignKey(name = "fk_cj_task"))
    private CareTask relatedTask;
}

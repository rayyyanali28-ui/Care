package com.careweave.service;

import com.careweave.dto.CareJournalFormDto;
import com.careweave.entity.*;
import com.careweave.entity.enums.JournalEntryType;
import com.careweave.exception.ResourceNotFoundException;
import com.careweave.repository.CareJournalRepository;
import com.careweave.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CareJournalService {

    private final CareJournalRepository careJournalRepository;
    private final PatientRepository patientRepository;

    @Transactional
    public CareJournalEntry addEntry(Family family, User author, CareJournalFormDto form, CareTask relatedTask) {
        Patient patient = patientRepository.findByFamilyId(family.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found for this workspace."));

        CareJournalEntry entry = CareJournalEntry.builder()
                .family(family)
                .patient(patient)
                .author(author)
                .entryType(form.getEntryType())
                .title(form.getTitle() != null && !form.getTitle().isBlank()
                        ? form.getTitle().trim()
                        : form.getEntryType().getDisplayName())
                .content(form.getContent().trim())
                .entryDate(form.getEntryDate() != null ? form.getEntryDate() : LocalDate.now())
                .relatedTask(relatedTask)
                .build();
        return careJournalRepository.save(entry);
    }

    @Transactional
    public CareJournalEntry recordSystemEvent(Family family,
                                              Patient patient,
                                              User author,
                                              JournalEntryType type,
                                              String title,
                                              String content,
                                              CareTask relatedTask) {
        CareJournalEntry entry = CareJournalEntry.builder()
                .family(family)
                .patient(patient)
                .author(author)
                .entryType(type)
                .title(title)
                .content(content)
                .entryDate(LocalDate.now())
                .relatedTask(relatedTask)
                .build();
        return careJournalRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<CareJournalEntry> getEntries(Long familyId, LocalDate filterDate) {
        return careJournalRepository.findByFamilyIdAndOptionalDate(familyId, filterDate);
    }

    @Transactional(readOnly = true)
    public List<CareJournalEntry> getRecentEntries(Long familyId, int limit) {
        List<CareJournalEntry> all = careJournalRepository.findRecentByFamilyId(familyId);
        return all.size() > limit ? all.subList(0, limit) : all;
    }
}

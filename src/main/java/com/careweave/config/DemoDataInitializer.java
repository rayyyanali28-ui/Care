package com.careweave.config;

import com.careweave.entity.*;
import com.careweave.entity.enums.*;
import com.careweave.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class DemoDataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final FamilyRepository familyRepository;
    private final FamilyMemberRepository familyMemberRepository;
    private final PatientRepository patientRepository;
    private final CareTaskRepository careTaskRepository;
    private final TaskHistoryRepository taskHistoryRepository;
    private final AvailabilityRepository availabilityRepository;
    private final AvailabilitySlotRepository availabilitySlotRepository;
    private final PatientRequestRepository patientRequestRepository;
    private final CareJournalRepository careJournalRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${careweave.seed-demo:true}")
    private boolean seedDemo;

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedDemo || userRepository.count() > 0) {
            return;
        }
        log.info("Seeding CareWeave demonstration workspace data...");
        String demoHash = passwordEncoder.encode("CareWeave@2026");

        // Primary Workspace Users
        User ananya = saveUser("Ananya Kulkarni", "ananya@careweave.demo", "+91 98201 11001", Role.FAMILY_ADMIN, demoHash);
        User rohan = saveUser("Rohan Kulkarni", "rohan@careweave.demo", "+91 98201 11002", Role.FAMILY_MEMBER, demoHash);
        User meera = saveUser("Meera Kulkarni", "meera@careweave.demo", "+91 98201 11003", Role.FAMILY_MEMBER, demoHash);
        User rajeshUser = saveUser("Rajesh Kulkarni", "rajesh@careweave.demo", "+91 98201 11004", Role.PATIENT, demoHash);

        Family kulkarniFamily = familyRepository.save(Family.builder()
                .familyName("Kulkarni Family Care")
                .inviteCode("CW-CARE-2026")
                .careSummary("Post-operative recovery coordination following right knee replacement surgery.")
                .reminderMinutesBefore(15)
                .overdueGraceMinutes(15)
                .requestEscalationMinutes(10)
                .createdBy(ananya)
                .build());

        addMember(kulkarniFamily, ananya, Role.FAMILY_ADMIN, "Daughter (Primary Coordinator)", true);
        addMember(kulkarniFamily, rohan, Role.FAMILY_MEMBER, "Son", false);
        addMember(kulkarniFamily, meera, Role.FAMILY_MEMBER, "Spouse", true);
        addMember(kulkarniFamily, rajeshUser, Role.PATIENT, "Patient", false);

        Patient rajeshPatient = patientRepository.save(Patient.builder()
                .family(kulkarniFamily)
                .user(rajeshUser)
                .fullName("Rajesh Kulkarni")
                .age(68)
                .gender("Male")
                .bloodGroup("O+")
                .dischargeDate(LocalDate.now().minusDays(4))
                .hospitalName("Sahyadri Specialty Hospital")
                .primaryCondition("Post Total Knee Replacement Recovery")
                .careInstructions("1. Keep surgical dressing dry and clean.\n2. Walk 10 minutes with walker after afternoon physiotherapy.\n3. Ensure 2L hydration daily alongside prescribed medications.")
                .allergies("Penicillin, Sulfa drugs")
                .mobilityNotes("Uses front-wheeled walker; requires supervision on stairs.")
                .emergencyContactName("Ananya Kulkarni")
                .emergencyContactPhone("+91 98201 11001")
                .doctorName("Dr. Arvind Deshpande (Orthopedics)")
                .doctorPhone("+91 20 6721 4400")
                .build());

        Availability availAnanya = availabilityRepository.save(Availability.builder()
                .family(kulkarniFamily).user(ananya).status(AvailabilityStatus.AVAILABLE)
                .statusNote("Working from home today — available for meds & doctor calls").build());
        Availability availRohan = availabilityRepository.save(Availability.builder()
                .family(kulkarniFamily).user(rohan).status(AvailabilityStatus.AVAILABLE)
                .statusNote("At home until 6:00 PM").build());
        availabilityRepository.save(Availability.builder()
                .family(kulkarniFamily).user(meera).status(AvailabilityStatus.BUSY)
                .statusNote("Preparing lunch & pharmacy run").build());

        availabilitySlotRepository.save(AvailabilitySlot.builder()
                .availability(availAnanya).family(kulkarniFamily).user(ananya)
                .dayOfWeek(LocalDate.now().getDayOfWeek())
                .startTime(LocalTime.of(8, 0)).endTime(LocalTime.of(14, 0))
                .slotStatus(AvailabilityStatus.AVAILABLE).label("Morning Care Shift").active(true).build());
        availabilitySlotRepository.save(AvailabilitySlot.builder()
                .availability(availRohan).family(kulkarniFamily).user(rohan)
                .dayOfWeek(LocalDate.now().getDayOfWeek())
                .startTime(LocalTime.of(14, 0)).endTime(LocalTime.of(21, 0))
                .slotStatus(AvailabilityStatus.AVAILABLE).label("Afternoon & Evening Shift").active(true).build());

        LocalDate today = LocalDate.now();
        CareTask t1 = careTaskRepository.save(CareTask.builder()
                .family(kulkarniFamily).patient(rajeshPatient)
                .title("Morning Pain Relief & Blood Thinner")
                .description("Administer prescribed morning dose with warm water after light breakfast.")
                .category(TaskCategory.MEDICATION).priority(TaskPriority.CRITICAL).criticalTask(true)
                .scheduledDate(today).scheduledTime(LocalTime.of(8, 30))
                .assignedCaregiver(ananya).createdBy(ananya)
                .status(TaskStatus.COMPLETED).caregiverConfirmed(true).patientConfirmed(true)
                .patientConfirmedAt(LocalDateTime.now().minusHours(2))
                .completedAt(LocalDateTime.now().minusHours(2)).completedBy(ananya)
                .completionNotes("Taken smoothly with toast and tea.")
                .reminderSent(true)
                .build());

        CareTask t2 = careTaskRepository.save(CareTask.builder()
                .family(kulkarniFamily).patient(rajeshPatient)
                .title("Balanced Lunch & Hydration Check")
                .description("Low-sodium dal khichdi, steamed vegetables, and 250ml water.")
                .category(TaskCategory.MEALS_FEEDING).priority(TaskPriority.MEDIUM).criticalTask(false)
                .scheduledDate(today).scheduledTime(LocalTime.of(12, 30))
                .assignedCaregiver(meera).createdBy(ananya)
                .status(TaskStatus.COMPLETED).caregiverConfirmed(true).patientConfirmed(false)
                .completedAt(LocalDateTime.now().minusMinutes(35)).completedBy(meera)
                .completionNotes("Patient finished 90% of lunch comfortably.")
                .reminderSent(true)
                .build());

        CareTask t3 = careTaskRepository.save(CareTask.builder()
                .family(kulkarniFamily).patient(rajeshPatient)
                .title("Knee Dressing Inspection & Ice Pack")
                .description("Inspect surgical bandage for dryness and apply wrapped cold pack for 15 minutes.")
                .category(TaskCategory.WOUND_CARE).priority(TaskPriority.HIGH).criticalTask(true)
                .scheduledDate(today).scheduledTime(LocalTime.now().plusMinutes(45).withSecond(0).withNano(0))
                .assignedCaregiver(rohan).createdBy(ananya)
                .status(TaskStatus.ASSIGNED)
                .build());

        CareTask t4 = careTaskRepository.save(CareTask.builder()
                .family(kulkarniFamily).patient(rajeshPatient)
                .title("Evening Blood Pressure & SpO2 Check")
                .description("Record systolic/diastolic BP, pulse rate, and oxygen saturation.")
                .category(TaskCategory.VITAL_SIGNS).priority(TaskPriority.HIGH).criticalTask(true)
                .scheduledDate(today).scheduledTime(LocalTime.of(18, 30))
                .assignedCaregiver(null).createdBy(ananya)
                .status(TaskStatus.UNCLAIMED)
                .build());

        CareTask t5 = careTaskRepository.save(CareTask.builder()
                .family(kulkarniFamily).patient(rajeshPatient)
                .title("Guided Knee Flexion Exercises")
                .description("10 gentle heel slides and ankle pumps as instructed by physiotherapist.")
                .category(TaskCategory.PHYSICAL_THERAPY).priority(TaskPriority.MEDIUM).criticalTask(false)
                .scheduledDate(today).scheduledTime(LocalTime.of(17, 0))
                .assignedCaregiver(null).createdBy(ananya)
                .status(TaskStatus.UNCLAIMED)
                .build());

        CareTask t6 = careTaskRepository.save(CareTask.builder()
                .family(kulkarniFamily).patient(rajeshPatient)
                .title("Night Antibiotic Dose")
                .description("Administer 1 tablet after dinner; verify no nausea.")
                .category(TaskCategory.MEDICATION).priority(TaskPriority.CRITICAL).criticalTask(true)
                .scheduledDate(today).scheduledTime(LocalTime.of(21, 0))
                .assignedCaregiver(ananya).createdBy(ananya)
                .status(TaskStatus.ASSIGNED)
                .build());

        logTaskHistory(kulkarniFamily, t1, ananya, TaskAction.COMPLETED, TaskStatus.ASSIGNED, TaskStatus.COMPLETED, "Morning medication confirmed.");
        logTaskHistory(kulkarniFamily, t2, meera, TaskAction.COMPLETED, TaskStatus.ASSIGNED, TaskStatus.COMPLETED, "Lunch served and completed.");
        logTaskHistory(kulkarniFamily, t3, ananya, TaskAction.ASSIGNED, TaskStatus.UNCLAIMED, TaskStatus.ASSIGNED, "Assigned to Rohan Kulkarni.");
        logTaskHistory(kulkarniFamily, t4, ananya, TaskAction.CREATED, null, TaskStatus.UNCLAIMED, "Waiting for caregiver claim.");

        careJournalRepository.save(CareJournalEntry.builder()
                .family(kulkarniFamily).patient(rajeshPatient).author(ananya)
                .entryType(JournalEntryType.TASK_COMPLETION).title("Morning medication completed")
                .content("Medication task completed by Ananya. Pain level reported 3/10, steady improvement.")
                .entryDate(today).relatedTask(t1).build());

        careJournalRepository.save(CareJournalEntry.builder()
                .family(kulkarniFamily).patient(rajeshPatient).author(meera)
                .entryType(JournalEntryType.MEAL).title("Patient completed lunch")
                .content("Patient completed lunch with good appetite and drank a full glass of water.")
                .entryDate(today).relatedTask(t2).build());

        careJournalRepository.save(CareJournalEntry.builder()
                .family(kulkarniFamily).patient(rajeshPatient).author(rohan)
                .entryType(JournalEntryType.OBSERVATION).title("Morning mobility check")
                .content("Walked across the living room using walker with steady balance. Seemed cheerful.")
                .entryDate(today).build());

        patientRequestRepository.save(PatientRequest.builder()
                .family(kulkarniFamily).patient(rajeshPatient).requestedBy(rajeshUser)
                .category(RequestCategory.WATER).priority(RequestPriority.NORMAL)
                .details("Could someone bring a warm glass of water?")
                .status(RequestStatus.ROUTED).routedCaregiver(ananya)
                .build());

        notificationRepository.save(Notification.builder()
                .family(kulkarniFamily).recipient(ananya)
                .type(NotificationType.PATIENT_HELP_REQUEST)
                .title("Patient Help Request: Water")
                .message("Rajesh Kulkarni requested Water. Routed to you as an available caregiver.")
                .severity(NotificationSeverity.INFO).referenceType("PATIENT_REQUEST").read(false)
                .build());

        notificationRepository.save(Notification.builder()
                .family(kulkarniFamily).recipient(rohan)
                .type(NotificationType.TASK_ASSIGNED)
                .title("Assigned Care Task: Knee Dressing Inspection & Ice Pack")
                .message("Scheduled today. Please confirm completion once finished.")
                .severity(NotificationSeverity.INFO).referenceType("CARE_TASK").referenceId(t3.getId()).read(false)
                .build());

        // Second isolated family workspace for security isolation verification
        User vikram = saveUser("Vikram Deshmukh", "vikram@careweave.demo", "+91 98209 22001", Role.FAMILY_ADMIN, demoHash);
        Family deshmukhFamily = familyRepository.save(Family.builder()
                .familyName("Deshmukh Family Care")
                .inviteCode("CW-DESH-2026")
                .careSummary("Post-cardiac recovery monitoring workspace.")
                .createdBy(vikram).build());
        addMember(deshmukhFamily, vikram, Role.FAMILY_ADMIN, "Primary Caregiver", true);
        patientRepository.save(Patient.builder()
                .family(deshmukhFamily).fullName("Suhasini Deshmukh").age(72)
                .primaryCondition("Post-Angioplasty Rest & Monitoring")
                .build());
        availabilityRepository.save(Availability.builder()
                .family(deshmukhFamily).user(vikram).status(AvailabilityStatus.AVAILABLE).build());

        log.info("CareWeave demo data initialized. Invite code: CW-CARE-2026");
    }

    private User saveUser(String name, String email, String phone, Role role, String hash) {
        return userRepository.save(User.builder()
                .fullName(name).email(email).phoneNumber(phone)
                .passwordHash(hash).role(role).active(true).build());
    }

    private void addMember(Family family, User user, Role role, String label, boolean primary) {
        familyMemberRepository.save(FamilyMember.builder()
                .family(family).user(user).memberRole(role)
                .relationshipLabel(label).primaryContact(primary).active(true)
                .joinedAt(LocalDateTime.now()).build());
    }

    private void logTaskHistory(Family family, CareTask task, User actor, TaskAction action,
                                TaskStatus prev, TaskStatus next, String notes) {
        taskHistoryRepository.save(TaskHistory.builder()
                .family(family).task(task).actor(actor).action(action)
                .previousStatus(prev).newStatus(next).notes(notes).build());
    }
}

package com.careweave;

import com.careweave.dto.*;
import com.careweave.entity.*;
import com.careweave.entity.enums.*;
import com.careweave.exception.BusinessValidationException;
import com.careweave.exception.ResourceNotFoundException;
import com.careweave.repository.*;
import com.careweave.scheduler.CareReminderAndEscalationScheduler;
import com.careweave.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CareWeaveWorkflowTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthAndWorkspaceService authAndWorkspaceService;
    @Autowired private CareTaskService careTaskService;
    @Autowired private AvailabilityService availabilityService;
    @Autowired private PatientRequestService patientRequestService;
    @Autowired private CareJournalService careJournalService;
    @Autowired private NotificationService notificationService;
    @Autowired private CareReminderAndEscalationScheduler scheduler;

    @Autowired private UserRepository userRepository;
    @Autowired private FamilyRepository familyRepository;
    @Autowired private CareTaskRepository careTaskRepository;
    @Autowired private EscalationLogRepository escalationLogRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private User adminA;
    private User memberA;
    private User patientA;
    private Family familyA;

    private User adminB;
    private Family familyB;

    @BeforeEach
    void setUp() {
        // Family A
        RegisterRequest regAdminA = new RegisterRequest();
        regAdminA.setFullName("Ananya Kulkarni");
        regAdminA.setEmail("ananya.test@careweave.demo");
        regAdminA.setPassword("CareWeave@2026");
        regAdminA.setConfirmPassword("CareWeave@2026");
        regAdminA.setRole(Role.FAMILY_ADMIN);
        regAdminA.setWorkspaceMode("CREATE");
        regAdminA.setFamilyName("Kulkarni Family");
        regAdminA.setPatientName("Rajesh Kulkarni");
        adminA = authAndWorkspaceService.registerUser(regAdminA);
        familyA = authAndWorkspaceService.getUserMemberships(adminA.getId()).get(0).getFamily();

        RegisterRequest regMemberA = new RegisterRequest();
        regMemberA.setFullName("Rohan Kulkarni");
        regMemberA.setEmail("rohan.test@careweave.demo");
        regMemberA.setPassword("CareWeave@2026");
        regMemberA.setConfirmPassword("CareWeave@2026");
        regMemberA.setRole(Role.FAMILY_MEMBER);
        regMemberA.setWorkspaceMode("JOIN");
        regMemberA.setInviteCode(familyA.getInviteCode());
        regMemberA.setRelationshipLabel("Son");
        memberA = authAndWorkspaceService.registerUser(regMemberA);

        RegisterRequest regPatientA = new RegisterRequest();
        regPatientA.setFullName("Rajesh Kulkarni");
        regPatientA.setEmail("rajesh.test@careweave.demo");
        regPatientA.setPassword("CareWeave@2026");
        regPatientA.setConfirmPassword("CareWeave@2026");
        regPatientA.setRole(Role.PATIENT);
        regPatientA.setWorkspaceMode("JOIN");
        regPatientA.setInviteCode(familyA.getInviteCode());
        patientA = authAndWorkspaceService.registerUser(regPatientA);

        // Isolated Family B
        RegisterRequest regAdminB = new RegisterRequest();
        regAdminB.setFullName("Vikram Deshmukh");
        regAdminB.setEmail("vikram.test@careweave.demo");
        regAdminB.setPassword("CareWeave@2026");
        regAdminB.setConfirmPassword("CareWeave@2026");
        regAdminB.setRole(Role.FAMILY_ADMIN);
        regAdminB.setWorkspaceMode("CREATE");
        regAdminB.setFamilyName("Deshmukh Family");
        regAdminB.setPatientName("Suhasini Deshmukh");
        adminB = authAndWorkspaceService.registerUser(regAdminB);
        familyB = authAndWorkspaceService.getUserMemberships(adminB.getId()).get(0).getFamily();
    }

    @Test
    void testPublicPagesAndAuthenticationFlows() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/about")).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());
        mockMvc.perform(get("/join-family")).andExpect(status().isOk());

        // BCrypt verification & duplicate email prevention
        assertThat(passwordEncoder.matches("CareWeave@2026", adminA.getPasswordHash())).isTrue();
        RegisterRequest dup = new RegisterRequest();
        dup.setFullName("Dup");
        dup.setEmail("ananya.test@careweave.demo");
        dup.setPassword("CareWeave@2026");
        dup.setConfirmPassword("CareWeave@2026");
        dup.setRole(Role.FAMILY_MEMBER);
        assertThatThrownBy(() -> authAndWorkspaceService.registerUser(dup))
                .isInstanceOf(BusinessValidationException.class);

        // Role-based login redirects
        mockMvc.perform(formLogin("/login").user("email", "ananya.test@careweave.demo").password("CareWeave@2026"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/family/dashboard"));

        mockMvc.perform(formLogin("/login").user("email", "rajesh.test@careweave.demo").password("CareWeave@2026"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/patient/dashboard"));

        // Invalid credentials
        mockMvc.perform(formLogin("/login").user("email", "ananya.test@careweave.demo").password("wrongpass"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"));

        // Register & create a new family workspace via HTTP POST (even when role=FAMILY_MEMBER)
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Rayyan Ali")
                        .param("email", "rayyan.test@careweave.demo")
                        .param("phoneNumber", "+91 9876543210")
                        .param("role", "FAMILY_MEMBER")
                        .param("password", "CareWeave@2026")
                        .param("confirmPassword", "CareWeave@2026")
                        .param("workspaceMode", "CREATE")
                        .param("familyName", "Rayyan Family Care")
                        .param("patientName", "Ali Senior"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        User rayyan = userRepository.findByEmailIgnoreCase("rayyan.test@careweave.demo").orElseThrow();
        assertThat(authAndWorkspaceService.getUserMemberships(rayyan.getId())).hasSize(1);
    }

    @Test
    void testRoleBasedAndCrossFamilyIsolation() throws Exception {
        // Unauthenticated protected route redirects to login
        mockMvc.perform(get("/family/dashboard"))
                .andExpect(status().is3xxRedirection());

        // Role separation: Patient cannot open family dashboard; Caregiver cannot open patient dashboard
        mockMvc.perform(get("/family/dashboard")
                        .with(user(new com.careweave.security.CareWeaveUserDetails(patientA))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/patient/dashboard")
                        .with(user(new com.careweave.security.CareWeaveUserDetails(adminA))))
                .andExpect(status().isForbidden());

        // Cross-family isolation at service layer
        CareTaskFormDto taskForm = new CareTaskFormDto();
        taskForm.setTitle("Family A Secret Medication");
        taskForm.setCategory(TaskCategory.MEDICATION);
        taskForm.setPriority(TaskPriority.CRITICAL);
        taskForm.setScheduledDate(LocalDate.now());
        taskForm.setScheduledTime(LocalTime.of(10, 0));
        CareTask taskA = careTaskService.createTask(familyA.getId(), adminA, taskForm);

        assertThatThrownBy(() -> careTaskService.getTaskDetail(familyB.getId(), taskA.getId()))
                .isInstanceOf(ResourceNotFoundException.class);

        // Admin B via HTTP session cannot access Family A task ID
        mockMvc.perform(get("/family/tasks/" + taskA.getId())
                        .with(user(new com.careweave.security.CareWeaveUserDetails(adminB))))
                .andExpect(status().isNotFound());
    }

    @Test
    void testTaskLifecycleAvailabilityAndDualConfirmation() {
        // Set memberA to SLEEPING
        AvailabilityUpdateDto sleepDto = new AvailabilityUpdateDto();
        sleepDto.setStatus(AvailabilityStatus.SLEEPING);
        sleepDto.setStatusNote("Night rest");
        availabilityService.updateMyAvailability(familyA, memberA, sleepDto);

        // Assigning to unavailable caregiver without confirmation warns & blocks
        CareTaskFormDto form = new CareTaskFormDto();
        form.setTitle("Afternoon Medication");
        form.setCategory(TaskCategory.MEDICATION);
        form.setPriority(TaskPriority.CRITICAL);
        form.setCriticalTask(true);
        form.setScheduledDate(LocalDate.now());
        form.setScheduledTime(LocalTime.of(14, 0));
        form.setAssignedCaregiverId(memberA.getId());
        form.setConfirmUnavailableAssignment(false);

        assertThatThrownBy(() -> careTaskService.createTask(familyA.getId(), adminA, form))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Sleeping");

        // Create unclaimed task instead, then claim by adminA
        form.setAssignedCaregiverId(null);
        CareTask unclaimed = careTaskService.createTask(familyA.getId(), adminA, form);
        assertThat(unclaimed.getStatus()).isEqualTo(TaskStatus.UNCLAIMED);

        CareTask claimed = careTaskService.claimTask(familyA.getId(), unclaimed.getId(), adminA);
        assertThat(claimed.getStatus()).isEqualTo(TaskStatus.ASSIGNED);
        assertThat(claimed.getAssignedCaregiver().getId()).isEqualTo(adminA.getId());

        // Complete task & verify journal + separate patient confirmation
        CompleteTaskDto completeDto = new CompleteTaskDto();
        completeDto.setConfirmCompleted(true);
        completeDto.setCompletionNotes("Given after lunch");
        CareTask completed = careTaskService.completeTask(familyA.getId(), claimed.getId(), adminA, completeDto);

        assertThat(completed.getStatus()).isEqualTo(TaskStatus.COMPLETED);
        assertThat(completed.isCaregiverConfirmed()).isTrue();
        assertThat(completed.isPatientConfirmed()).isFalse();

        CareTask patientConfirmed = careTaskService.confirmCareByPatient(familyA.getId(), completed.getId(), patientA);
        assertThat(patientConfirmed.isPatientConfirmed()).isTrue();
        assertThat(patientConfirmed.getPatientConfirmedAt()).isNotNull();

        List<TaskHistory> history = careTaskService.getTaskHistory(familyA.getId(), completed.getId());
        assertThat(history).hasSizeGreaterThanOrEqualTo(4);
        assertThat(careJournalService.getEntries(familyA.getId(), LocalDate.now())).isNotEmpty();
    }

    @Test
    void testRemindersOverdueEscalationAndPatientRequests() {
        // 1. Upcoming reminder (10 mins from now, within 15-min lead)
        LocalDateTime soon = LocalDateTime.now().plusMinutes(10);
        CareTaskFormDto soonForm = new CareTaskFormDto();
        soonForm.setTitle("Upcoming Vital Check");
        soonForm.setCategory(TaskCategory.VITAL_SIGNS);
        soonForm.setPriority(TaskPriority.MEDIUM);
        soonForm.setScheduledDate(soon.toLocalDate());
        soonForm.setScheduledTime(soon.toLocalTime().withSecond(0).withNano(0));
        soonForm.setAssignedCaregiverId(adminA.getId());
        CareTask soonTask = careTaskService.createTask(familyA.getId(), adminA, soonForm);

        // 2. Overdue critical task (45 mins ago, past 15-min grace)
        LocalDateTime past = LocalDateTime.now().minusMinutes(45);
        CareTaskFormDto overdueForm = new CareTaskFormDto();
        overdueForm.setTitle("Critical Insulin Dose");
        overdueForm.setCategory(TaskCategory.MEDICATION);
        overdueForm.setPriority(TaskPriority.CRITICAL);
        overdueForm.setCriticalTask(true);
        overdueForm.setScheduledDate(past.toLocalDate());
        overdueForm.setScheduledTime(past.toLocalTime().withSecond(0).withNano(0));
        overdueForm.setAssignedCaregiverId(adminA.getId());
        CareTask overdueTask = careTaskService.createTask(familyA.getId(), adminA, overdueForm);

        // Run scheduler twice — must not create duplicate escalations/reminders
        scheduler.monitorCareTasksAndRequests();
        scheduler.monitorCareTasksAndRequests();

        CareTask reloadedSoon = careTaskRepository.findById(soonTask.getId()).orElseThrow();
        assertThat(reloadedSoon.isReminderSent()).isTrue();

        CareTask reloadedOverdue = careTaskRepository.findById(overdueTask.getId()).orElseThrow();
        assertThat(reloadedOverdue.getStatus()).isEqualTo(TaskStatus.ESCALATED);
        assertThat(reloadedOverdue.isOverdueNotified()).isTrue();
        assertThat(reloadedOverdue.isEscalated()).isTrue();

        List<EscalationLog> logs = escalationLogRepository.findByCareTaskIdAndResolvedFalse(overdueTask.getId());
        assertThat(logs).hasSize(1);
        assertThat(logs.get(0).getReason()).contains("Care confirmation overdue");

        // Another caregiver claims & completes escalated task -> escalation resolves
        careTaskService.claimTask(familyA.getId(), overdueTask.getId(), memberA);
        CompleteTaskDto completeDto = new CompleteTaskDto();
        completeDto.setConfirmCompleted(true);
        careTaskService.completeTask(familyA.getId(), overdueTask.getId(), memberA, completeDto);
        assertThat(escalationLogRepository.findByCareTaskIdAndResolvedFalse(overdueTask.getId())).isEmpty();

        // Patient request routing & emergency
        PatientRequestFormDto waterReq = new PatientRequestFormDto();
        waterReq.setCategory(RequestCategory.WATER);
        waterReq.setDetails("Warm water");
        PatientRequest routed = patientRequestService.submitRequest(familyA, patientA, waterReq);
        assertThat(routed.getStatus()).isEqualTo(RequestStatus.ROUTED);
        assertThat(routed.getRoutedCaregiver()).isNotNull();

        patientRequestService.acceptRequest(familyA.getId(), routed.getId(), adminA);
        PatientRequest resolved = patientRequestService.resolveRequest(familyA.getId(), routed.getId(), adminA, "Delivered");
        assertThat(resolved.getStatus()).isEqualTo(RequestStatus.RESOLVED);

        PatientRequestFormDto emergencyReq = new PatientRequestFormDto();
        emergencyReq.setCategory(RequestCategory.EMERGENCY);
        PatientRequest emergency = patientRequestService.submitRequest(familyA, patientA, emergencyReq);
        assertThat(emergency.getPriority()).isEqualTo(RequestPriority.EMERGENCY);
        assertThat(emergency.getStatus()).isEqualTo(RequestStatus.ESCALATED);
        assertThat(notificationRepository.countByFamilyIdAndRecipientIdAndReadFalse(familyA.getId(), memberA.getId()))
                .isGreaterThan(0);
    }

    @Test
    void testHttpEndpointsForFamilyAndPatientDashboards() throws Exception {
        mockMvc.perform(get("/family/dashboard")
                        .with(user(new com.careweave.security.CareWeaveUserDetails(adminA))))
                .andExpect(status().isOk())
                .andExpect(view().name("family/dashboard"));

        mockMvc.perform(get("/family/tasks")
                        .with(user(new com.careweave.security.CareWeaveUserDetails(adminA))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/family/availability")
                        .with(user(new com.careweave.security.CareWeaveUserDetails(adminA))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/family/journal")
                        .with(user(new com.careweave.security.CareWeaveUserDetails(adminA))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/family/members")
                        .with(user(new com.careweave.security.CareWeaveUserDetails(adminA))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/family/settings")
                        .with(user(new com.careweave.security.CareWeaveUserDetails(adminA))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/patient/dashboard")
                        .with(user(new com.careweave.security.CareWeaveUserDetails(patientA))))
                .andExpect(status().isOk())
                .andExpect(view().name("patient/dashboard"));

        mockMvc.perform(post("/patient/requests/quick")
                        .param("category", "WATER")
                        .with(csrf())
                        .with(user(new com.careweave.security.CareWeaveUserDetails(patientA))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/patient/dashboard"));
    }
}

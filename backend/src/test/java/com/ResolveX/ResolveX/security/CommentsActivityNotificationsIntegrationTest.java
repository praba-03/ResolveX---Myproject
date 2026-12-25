package com.ResolveX.ResolveX.security;

import com.ResolveX.ResolveX.entity.Incident;
import com.ResolveX.ResolveX.entity.IncidentActivity;
import com.ResolveX.ResolveX.entity.IncidentComment;
import com.ResolveX.ResolveX.entity.Notification;
import com.ResolveX.ResolveX.entity.Technician;
import com.ResolveX.ResolveX.entity.User;
import com.ResolveX.ResolveX.entity.UserRole;
import com.ResolveX.ResolveX.repository.IncidentActivityRepository;
import com.ResolveX.ResolveX.repository.IncidentCommentRepository;
import com.ResolveX.ResolveX.repository.IncidentRepository;
import com.ResolveX.ResolveX.repository.NotificationRepository;
import com.ResolveX.ResolveX.repository.TechnicianRepository;
import com.ResolveX.ResolveX.repository.UserRepository;
import com.ResolveX.ResolveX.service.IncidentActivityService;
import com.ResolveX.ResolveX.service.JwtService;
import com.ResolveX.ResolveX.service.NotificationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CommentsActivityNotificationsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TechnicianRepository technicianRepository;

    @Autowired
    private IncidentRepository incidentRepository;

    @Autowired
    private IncidentCommentRepository commentRepository;

    @Autowired
    private IncidentActivityRepository activityRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private JwtService jwtService;

    private User admin;
    private User owner;
    private User otherUser;
    private User technicianUser;
    private User otherTechnicianUser;
    private Technician technician;
    private Incident incident;

    @BeforeEach
    void setUp() {
        clearRecords();

        admin = saveUser("Admin One", "admin@example.test", UserRole.ADMIN);
        owner = saveUser("Owner User", "owner@example.test", UserRole.USER);
        otherUser = saveUser("Other User", "other@example.test", UserRole.USER);
        technicianUser = saveUser("Tech One", "tech-one@example.test", UserRole.TECHNICIAN);
        otherTechnicianUser = saveUser("Tech Two", "tech-two@example.test", UserRole.TECHNICIAN);

        technician = technicianRepository.saveAndFlush(
                new Technician("Tech One", technicianUser.getEmail(), "Network")
        );
        technicianRepository.saveAndFlush(
                new Technician("Tech Two", otherTechnicianUser.getEmail(), "Hardware")
        );

        incident = new Incident("VPN outage", "Cannot connect to VPN", "OPEN", "HIGH", "NETWORK");
        incident.setOwner(owner);
        incident.setTechnician(technician);
        incident = incidentRepository.saveAndFlush(incident);
    }

    @AfterEach
    void cleanUp() {
        clearRecords();
    }

    @Test
    void commentsEnforceAuthorizationAndInternalNotePrivacy() throws Exception {
        // Unauthenticated rejected
        mockMvc.perform(get("/api/incidents/{id}/comments", incident.getId()))
                .andExpect(status().isUnauthorized());

        // Non-owner user and unassigned technician rejected
        mockMvc.perform(auth(get("/api/incidents/{id}/comments", incident.getId()), otherUser))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(post("/api/incidents/{id}/comments", incident.getId()), otherUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"body":"Unauthorized comment","internal":false}
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(get("/api/incidents/{id}/comments", incident.getId()), otherTechnicianUser))
                .andExpect(status().isForbidden());

        // Owner USER cannot create an internal note
        mockMvc.perform(auth(post("/api/incidents/{id}/comments", incident.getId()), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"body":"Sneaky internal note","internal":true}
                                """))
                .andExpect(status().isForbidden());

        // Blank comment rejected
        mockMvc.perform(auth(post("/api/incidents/{id}/comments", incident.getId()), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"body":"   ","internal":false}
                                """))
                .andExpect(status().isBadRequest());

        // Owner USER creates public comment
        mockMvc.perform(auth(post("/api/incidents/{id}/comments", incident.getId()), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"body":"VPN fails after login","internal":false}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.internal").value(false))
                .andExpect(jsonPath("$.body").value("VPN fails after login"))
                .andExpect(jsonPath("$.authorName").value("Owner User"));

        // Assigned TECHNICIAN creates internal note
        mockMvc.perform(auth(post("/api/incidents/{id}/comments", incident.getId()), technicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"body":"Internal firewall debug details","internal":true}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.internal").value(true));

        // Owner sees ONLY public comments
        mockMvc.perform(auth(get("/api/incidents/{id}/comments", incident.getId()), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].body").value("VPN fails after login"));

        // Admin and assigned technician see BOTH public and internal comments
        mockMvc.perform(auth(get("/api/incidents/{id}/comments", incident.getId()), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        mockMvc.perform(auth(get("/api/incidents/{id}/comments", incident.getId()), technicianUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // Internal note activity is hidden from owner USER, visible to ADMIN & TECHNICIAN
        mockMvc.perform(auth(get("/api/incidents/{id}/activity", incident.getId()), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].activityType", not(hasItem("INTERNAL_COMMENT_ADDED"))))
                .andExpect(jsonPath("$[*].activityType", hasItem("COMMENT_ADDED")));
        mockMvc.perform(auth(get("/api/incidents/{id}/activity", incident.getId()), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].activityType", hasItem("INTERNAL_COMMENT_ADDED")));

        // Owner was NOT notified about the internal note, while admin WAS notified
        List<Notification> ownerNotifications = notificationRepository
                .findByRecipient_EmailOrderByCreatedAtDescIdDesc(owner.getEmail());
        assertTrue(ownerNotifications.isEmpty());

        List<Notification> adminNotifications = notificationRepository
                .findByRecipient_EmailOrderByCreatedAtDescIdDesc(admin.getEmail());
        assertTrue(adminNotifications.stream()
                .anyMatch(n -> "COMMENT_ADDED".equals(n.getType())));
        assertTrue(adminNotifications.stream()
                .anyMatch(n -> "INTERNAL_COMMENT_ADDED".equals(n.getType())));
    }

    @Test
    void incidentLifecycleRecordsActivityTimelineAndPreventsDeletingAuditedIncident() throws Exception {
        // Create incident via API
        mockMvc.perform(auth(post("/api/incidents"), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Printer broken","description":"Paper jam","priority":"MEDIUM","category":"HARDWARE"}
                                """))
                .andExpect(status().isCreated());

        Incident created = incidentRepository.findAll().stream()
                .filter(i -> "Printer broken".equals(i.getTitle()))
                .findFirst()
                .orElseThrow();

        // Update incident
        mockMvc.perform(auth(put("/api/incidents/{id}", created.getId()), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Printer broken 2nd floor","description":"Paper jam","priority":"HIGH","category":"HARDWARE"}
                                """))
                .andExpect(status().isOk());

        // Assign technician
        mockMvc.perform(auth(patch("/api/incidents/{id}/assign", created.getId()), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"technicianId\":" + technician.getId() + "}"))
                .andExpect(status().isOk());

        // Move status ASSIGNED -> IN_PROGRESS -> RESOLVED
        mockMvc.perform(auth(patch("/api/incidents/{id}/status", created.getId()), technicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk());

        // Verify activity timeline captures every step
        List<IncidentActivity> timeline = activityRepository
                .findByIncident_IdOrderByCreatedAtDescIdDesc(created.getId());
        List<String> types = timeline.stream().map(IncidentActivity::getActivityType).toList();
        assertTrue(types.contains(IncidentActivityService.TYPE_INCIDENT_CREATED));
        assertTrue(types.contains(IncidentActivityService.TYPE_INCIDENT_UPDATED));
        assertTrue(types.contains(IncidentActivityService.TYPE_INCIDENT_ASSIGNED));
        assertTrue(types.contains(IncidentActivityService.TYPE_INCIDENT_STATUS_CHANGED));

        // API timeline access checks
        mockMvc.perform(auth(get("/api/incidents/{id}/activity", created.getId()), otherUser))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(get("/api/incidents/{id}/activity", created.getId()), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));

        // Deletion blocked with HTTP 409 Conflict to preserve audit history
        mockMvc.perform(auth(delete("/api/incidents/{id}", created.getId()), admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("comments or activity history")));
        assertTrue(incidentRepository.findById(created.getId()).isPresent());

        // Incident with only a comment is also protected from deletion
        IncidentComment comment = commentRepository.saveAndFlush(
                new IncidentComment(incident, owner, "Keep this audit record", false)
        );
        assertNotNull(comment.getId());
        mockMvc.perform(auth(delete("/api/incidents/{id}", incident.getId()), owner))
                .andExpect(status().isConflict());
    }

    @Test
    void notificationsEnforceOwnershipReadStateAndDuplicatePrevention() throws Exception {
        // Direct duplicate prevention via dedupe_key uniqueness
        boolean firstCreated = notificationService.createIfAbsent(
                owner,
                incident,
                "INCIDENT_ASSIGNED",
                "Assigned",
                "Incident assigned to Tech One",
                "incident:" + incident.getId() + ":dedupe-test:u:" + owner.getId()
        );
        boolean duplicateCreated = notificationService.createIfAbsent(
                owner,
                incident,
                "INCIDENT_ASSIGNED",
                "Assigned duplicate",
                "Should not be saved",
                "incident:" + incident.getId() + ":dedupe-test:u:" + owner.getId()
        );
        assertTrue(firstCreated);
        assertFalse(duplicateCreated);

        // Second notification for owner and one for otherUser
        notificationService.createIfAbsent(
                owner,
                incident,
                "COMMENT_ADDED",
                "Commented",
                "Tech One commented",
                "incident:" + incident.getId() + ":dedupe-test-2:u:" + owner.getId()
        );
        Notification otherUsersNotification = notificationRepository.saveAndFlush(
                new Notification(
                        otherUser,
                        null,
                        "INCIDENT_CREATED",
                        "Other user notice",
                        "Private to other user",
                        "other-user:notice:1"
                )
        );

        // Unauthenticated rejected
        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isUnauthorized());

        // Owner sees ONLY their own 2 notifications
        mockMvc.perform(auth(get("/api/notifications"), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        mockMvc.perform(auth(get("/api/notifications/unread-count"), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(2));

        // Owner cannot mark another user's notification read
        mockMvc.perform(auth(patch("/api/notifications/{id}/read", otherUsersNotification.getId()), owner))
                .andExpect(status().isForbidden());

        // Owner marks one notification read
        Long firstId = notificationRepository
                .findByRecipient_EmailOrderByCreatedAtDescIdDesc(owner.getEmail())
                .get(0)
                .getId();
        mockMvc.perform(auth(patch("/api/notifications/{id}/read", firstId), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true))
                .andExpect(jsonPath("$.readAt").isNotEmpty());

        mockMvc.perform(auth(get("/api/notifications/unread-count"), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));
        mockMvc.perform(auth(get("/api/notifications").param("unreadOnly", "true"), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Mark all read only affects the authenticated user
        mockMvc.perform(auth(patch("/api/notifications/read-all"), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedCount").value(1));
        mockMvc.perform(auth(get("/api/notifications/unread-count"), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));
        assertEquals(1, notificationRepository.countByRecipient_EmailAndReadAtIsNull(otherUser.getEmail()));

        // Re-assigning the exact same technician does not create duplicate assignment notifications
        mockMvc.perform(auth(patch("/api/incidents/{id}/assign", incident.getId()), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"technicianId\":" + technician.getId() + "}"))
                .andExpect(status().isOk());
        mockMvc.perform(auth(patch("/api/incidents/{id}/assign", incident.getId()), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"technicianId\":" + technician.getId() + "}"))
                .andExpect(status().isOk());
        assertEquals(
                1,
                notificationRepository.findByRecipient_EmailOrderByCreatedAtDescIdDesc(owner.getEmail()).stream()
                        .filter(n -> ("incident:" + incident.getId()
                                + ":assigned:t:" + technician.getId()
                                + ":u:" + owner.getId()).equals(n.getDedupeKey()))
                        .count()
        );
    }

    private User saveUser(String name, String email, UserRole role) {
        return userRepository.saveAndFlush(new User(name, email, "test-password", role));
    }

    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, User user) {
        return request.header("Authorization", "Bearer " + jwtService.generateToken(user));
    }

    private void clearRecords() {
        notificationRepository.deleteAll();
        commentRepository.deleteAll();
        activityRepository.deleteAll();
        incidentRepository.deleteAll();
        technicianRepository.deleteAll();
        userRepository.deleteAll();
    }
}

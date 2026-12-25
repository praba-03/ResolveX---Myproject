package com.ResolveX.ResolveX.security;

import com.ResolveX.ResolveX.entity.Incident;
import com.ResolveX.ResolveX.entity.Technician;
import com.ResolveX.ResolveX.entity.User;
import com.ResolveX.ResolveX.entity.UserRole;
import com.ResolveX.ResolveX.repository.IncidentActivityRepository;
import com.ResolveX.ResolveX.repository.IncidentCommentRepository;
import com.ResolveX.ResolveX.repository.IncidentRepository;
import com.ResolveX.ResolveX.repository.NotificationRepository;
import com.ResolveX.ResolveX.repository.TechnicianRepository;
import com.ResolveX.ResolveX.repository.UserRepository;
import com.ResolveX.ResolveX.service.JwtService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Date;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BackendAuthorizationIntegrationTest {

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
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${JWT_SECRET}")
    private String testJwtSecret;

    private User admin;
    private User owner;
    private User otherUser;
    private User technicianUser;
    private User otherTechnicianUser;
    private Technician technician;
    private Technician otherTechnician;
    private Incident ownedIncident;
    private Incident otherIncident;
    private Incident assignedIncident;
    private Incident otherAssignedIncident;

    @Test
    void corsUsesConfiguredDevelopmentOrigins() throws Exception {
        mockMvc.perform(options("/api/users")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "Access-Control-Allow-Origin",
                        "http://localhost:5173"
                ));

        mockMvc.perform(options("/api/users")
                        .header("Origin", "https://untrusted.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void removedDiagnosticEndpointIsNotPublic() throws Exception {
        mockMvc.perform(get("/api/test"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void priorityCatalogAndAdvancedReportsEnforceAdminAccess() throws Exception {
        mockMvc.perform(auth(get("/api/priorities"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));
        mockMvc.perform(auth(get("/api/priorities"), owner))
                .andExpect(status().isForbidden());

        mockMvc.perform(auth(get("/api/reports/advanced"), admin))
                .andExpect(status().isOk());
        mockMvc.perform(auth(get("/api/reports/advanced"), owner))
                .andExpect(status().isForbidden());

        mockMvc.perform(auth(post("/api/incidents"), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Invalid priority","description":"Description","priority":"SEVERE","category":"OTHER"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @BeforeEach
    void setUp() {
        clearRecords();

        admin = saveUser("admin@example.test", UserRole.ADMIN);
        owner = saveUser("owner@example.test", UserRole.USER);
        otherUser = saveUser("other@example.test", UserRole.USER);
        technicianUser = saveUser("tech-one@example.test", UserRole.TECHNICIAN);
        otherTechnicianUser = saveUser("tech-two@example.test", UserRole.TECHNICIAN);

        technician = technicianRepository.saveAndFlush(
                new Technician(technicianUser.getEmail(), technicianUser.getEmail(), "Network")
        );
        otherTechnician = technicianRepository.saveAndFlush(
                new Technician(otherTechnicianUser.getEmail(), otherTechnicianUser.getEmail(), "Hardware")
        );

        ownedIncident = saveIncident(
                "Owner incident", "OPEN", owner, null
        );
        otherIncident = saveIncident(
                "Other user incident", "OPEN", otherUser, null
        );
        assignedIncident = saveIncident(
                "Assigned to first technician", "ASSIGNED", otherUser, technician
        );
        otherAssignedIncident = saveIncident(
                "Assigned to second technician", "IN_PROGRESS", otherUser, otherTechnician
        );
    }

    @AfterEach
    void cleanUp() {
        clearRecords();
    }

    @Test
    void incidentListsAndReadsAreScopedByOwnerAndAssignment() throws Exception {
        mockMvc.perform(auth(get("/api/incidents"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));

        mockMvc.perform(auth(get("/api/incidents"), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(ownedIncident.getId().intValue()));

        mockMvc.perform(auth(get("/api/incidents"), technicianUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(assignedIncident.getId().intValue()));

        mockMvc.perform(auth(get("/api/incidents/{id}", ownedIncident.getId()), owner))
                .andExpect(status().isOk());
        mockMvc.perform(auth(get("/api/incidents/{id}", otherIncident.getId()), owner))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(get("/api/incidents/{id}", assignedIncident.getId()), technicianUser))
                .andExpect(status().isOk());
        mockMvc.perform(auth(get("/api/incidents/{id}", otherAssignedIncident.getId()), technicianUser))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(get("/api/incidents/{id}", assignedIncident.getId()), otherTechnicianUser))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(get("/api/incidents/{id}", otherIncident.getId()), admin))
                .andExpect(status().isOk());
    }

    @Test
    void technicianPermissionsRemainScopedToAssignedIncidents() throws Exception {
        mockMvc.perform(auth(get("/api/incidents"), technicianUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(assignedIncident.getId().intValue()));

        mockMvc.perform(auth(get("/api/incidents/{id}", assignedIncident.getId()), technicianUser))
                .andExpect(status().isOk());
        mockMvc.perform(auth(get("/api/incidents/{id}", otherAssignedIncident.getId()), technicianUser))
                .andExpect(status().isForbidden());

        mockMvc.perform(auth(patch("/api/incidents/{id}/status", assignedIncident.getId()), technicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk());
        assertEquals(
                "IN_PROGRESS",
                incidentRepository.findById(assignedIncident.getId()).orElseThrow().getStatus()
        );

        mockMvc.perform(auth(get("/api/users"), technicianUser))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(get("/api/technicians"), technicianUser))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(get("/api/technicians/team"), technicianUser))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(post("/api/technicians"), technicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Blocked\",\"email\":\"blocked@example.test\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(post("/api/technicians/{id}/account", technician.getId()), technicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"blocked-password\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void protectedIncidentUserAndTechnicianEndpointsRejectMissingBearerTokens() throws Exception {
        String incidentBody = """
                {"title":"No auth","description":"No auth","priority":"LOW","category":"OTHER"}
                """;

        mockMvc.perform(get("/api/incidents"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/incidents/{id}", ownedIncident.getId()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(incidentBody))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/incidents/{id}", ownedIncident.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(incidentBody))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/incidents/{id}/assign", ownedIncident.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"technicianId\":" + technician.getId() + "}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/incidents/{id}/status", ownedIncident.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ASSIGNED\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/incidents/{id}", ownedIncident.getId()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/users/{id}/status", owner.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/technicians"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/technicians/team"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/technicians")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"No auth","email":"no-auth@example.test"}
                                """))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/technicians/{id}/availability", technician.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":false}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void incidentCreationUsesAuthenticatedOwnerAndUpdatesOnlyPermittedFields() throws Exception {
        String createBody = """
                {
                  "title": "Created by authenticated user",
                  "description": "Description",
                  "priority": "HIGH",
                  "category": "NETWORK",
                  "status": "CLOSED",
                  "owner": {"id": %d},
                  "technician": {"id": %d}
                }
                """.formatted(otherUser.getId(), otherTechnician.getId());

        mockMvc.perform(auth(post("/api/incidents"), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated());

        Incident created = incidentRepository.findAll().stream()
                .filter(incident -> "Created by authenticated user".equals(incident.getTitle()))
                .findFirst()
                .orElseThrow();
        assertTrue(incidentRepository.findByOwner_Email(owner.getEmail()).stream()
                .anyMatch(incident -> incident.getId().equals(created.getId())));
        assertFalse(incidentRepository.findByOwner_Email(otherUser.getEmail()).stream()
                .anyMatch(incident -> incident.getId().equals(created.getId())));
        assertEquals("OPEN", created.getStatus());
        assertNull(created.getTechnician());

        mockMvc.perform(auth(post("/api/incidents"), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Admin incident","description":"Description","priority":"MEDIUM","category":"OTHER"}
                                """))
                .andExpect(status().isCreated());
        assertTrue(incidentRepository.findByOwner_Email(admin.getEmail()).stream()
                .anyMatch(incident -> "Admin incident".equals(incident.getTitle())));

        mockMvc.perform(auth(post("/api/incidents"), technicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"No","description":"No","priority":"LOW","category":"OTHER"}
                                """))
                .andExpect(status().isForbidden());

        String updateBody = """
                {
                  "title": "Updated by owner",
                  "description": "Updated description",
                  "priority": "CRITICAL",
                  "category": "SOFTWARE",
                  "status": "CLOSED",
                  "owner": {"id": %d},
                  "technician": {"id": %d}
                }
                """.formatted(otherUser.getId(), otherTechnician.getId());

        mockMvc.perform(auth(put("/api/incidents/{id}", ownedIncident.getId()), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk());

        Incident updated = incidentRepository.findById(ownedIncident.getId()).orElseThrow();
        assertEquals("Updated by owner", updated.getTitle());
        assertEquals("OPEN", updated.getStatus());
        assertNull(updated.getTechnician());
        assertTrue(incidentRepository.findByOwner_Email(owner.getEmail()).stream()
                .anyMatch(incident -> incident.getId().equals(updated.getId())));

        mockMvc.perform(auth(put("/api/incidents/{id}", otherIncident.getId()), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(put("/api/incidents/{id}", assignedIncident.getId()), technicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(put("/api/incidents/{id}", otherIncident.getId()), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk());
    }

    @Test
    void assignmentAndStatusUpdatesEnforceRolesAndWorkflow() throws Exception {
        String assignmentBody = """
                {"technicianId": %d}
                """.formatted(technician.getId());

        mockMvc.perform(auth(patch("/api/incidents/{id}/assign", ownedIncident.getId()), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentBody))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(patch("/api/incidents/{id}/assign", ownedIncident.getId()), technicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentBody))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(patch("/api/incidents/{id}/assign", ownedIncident.getId()), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentBody))
                .andExpect(status().isOk());

        Incident assigned = incidentRepository.findById(ownedIncident.getId()).orElseThrow();
        assertEquals("ASSIGNED", assigned.getStatus());
        assertEquals(technician.getId(), assigned.getTechnician().getId());

        mockMvc.perform(auth(patch("/api/incidents/{id}/status", assignedIncident.getId()), technicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(auth(patch("/api/incidents/{id}/status", otherAssignedIncident.getId()), technicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(patch("/api/incidents/{id}/status", assignedIncident.getId()), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(patch("/api/incidents/{id}/status", assignedIncident.getId()), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(auth(patch("/api/incidents/{id}/status", otherIncident.getId()), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(auth(patch("/api/incidents/{id}/status", assignedIncident.getId()), technicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"NOT_A_STATUS\"}"))
                .andExpect(status().isBadRequest());

        Technician unavailable = technicianRepository.saveAndFlush(
                new Technician("Unavailable", "unavailable@example.test", "Network")
        );
        unavailable.setAvailable(false);
        technicianRepository.saveAndFlush(unavailable);
        mockMvc.perform(auth(patch("/api/incidents/{id}/assign", otherIncident.getId()), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"technicianId\":" + unavailable.getId() + "}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void completeIncidentLifecyclePersistsStatusesAndEnforcesRoles() throws Exception {
        assertEquals("OPEN", incidentRepository.findById(ownedIncident.getId()).orElseThrow().getStatus());

        mockMvc.perform(auth(patch("/api/incidents/{id}/assign", ownedIncident.getId()), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"technicianId\":" + technician.getId() + "}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(auth(patch("/api/incidents/{id}/assign", ownedIncident.getId()), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"technicianId\":" + technician.getId() + "}"))
                .andExpect(status().isOk());
        assertEquals("ASSIGNED", incidentRepository.findById(ownedIncident.getId()).orElseThrow().getStatus());

        mockMvc.perform(auth(patch("/api/incidents/{id}/status", ownedIncident.getId()), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(patch("/api/incidents/{id}/status", ownedIncident.getId()), otherTechnicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(auth(patch("/api/incidents/{id}/status", ownedIncident.getId()), technicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk());
        assertEquals("IN_PROGRESS", incidentRepository.findById(ownedIncident.getId()).orElseThrow().getStatus());

        mockMvc.perform(auth(patch("/api/incidents/{id}/status", ownedIncident.getId()), otherTechnicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(auth(patch("/api/incidents/{id}/status", ownedIncident.getId()), technicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk());
        assertEquals("RESOLVED", incidentRepository.findById(ownedIncident.getId()).orElseThrow().getStatus());

        mockMvc.perform(auth(patch("/api/incidents/{id}/status", ownedIncident.getId()), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(auth(patch("/api/incidents/{id}/status", ownedIncident.getId()), technicianUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isOk());
        assertEquals("CLOSED", incidentRepository.findById(ownedIncident.getId()).orElseThrow().getStatus());
    }

    @Test
    void adminCanCreateTechnicianLoginAndTechnicianCanAuthenticate() throws Exception {
        Technician rosterTechnician = technicianRepository.saveAndFlush(
                new Technician(
                        "Account Technician",
                        "account-tech@example.test",
                        "Network"
                )
        );

        mockMvc.perform(auth(post("/api/technicians/{id}/account", rosterTechnician.getId()), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"isolated-test-password\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(auth(post("/api/technicians/{id}/account", rosterTechnician.getId()), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"isolated-test-password\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.message").exists());

        User technicianAccount = userRepository.findByEmail(rosterTechnician.getEmail()).orElseThrow();
        assertEquals("Account Technician", technicianAccount.getName());
        assertEquals(UserRole.TECHNICIAN, technicianAccount.getRole());
        assertTrue(passwordEncoder.matches(
                "isolated-test-password",
                technicianAccount.getPassword()
        ));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"account-tech@example.test","password":"isolated-test-password"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("TECHNICIAN"))
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.password").doesNotExist());

        mockMvc.perform(auth(post("/api/technicians/{id}/account", rosterTechnician.getId()), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"another-password\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void deletionIsLimitedToAdminsAndIncidentOwners() throws Exception {
        mockMvc.perform(auth(delete("/api/incidents/{id}", ownedIncident.getId()), owner))
                .andExpect(status().isNoContent());
        mockMvc.perform(auth(delete("/api/incidents/{id}", otherIncident.getId()), owner))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(delete("/api/incidents/{id}", assignedIncident.getId()), technicianUser))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(delete("/api/incidents/{id}", otherIncident.getId()), admin))
                .andExpect(status().isNoContent());
    }

    @Test
    void userAndTechnicianManagementEndpointsAreAdminOnly() throws Exception {
        for (User nonAdmin : List.of(owner, technicianUser)) {
            mockMvc.perform(auth(get("/api/users"), nonAdmin))
                    .andExpect(status().isForbidden());
            mockMvc.perform(auth(patch("/api/users/{id}/status", otherUser.getId()), nonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"enabled\":false}"))
                    .andExpect(status().isForbidden());

            mockMvc.perform(auth(get("/api/technicians"), nonAdmin))
                    .andExpect(status().isForbidden());
            mockMvc.perform(auth(get("/api/technicians/team"), nonAdmin))
                    .andExpect(status().isForbidden());
            mockMvc.perform(auth(post("/api/technicians"), nonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Blocked","email":"blocked@example.test"}
                                    """))
                    .andExpect(status().isForbidden());
            mockMvc.perform(auth(patch("/api/technicians/{id}/availability", technician.getId()), nonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"available\":false}"))
                    .andExpect(status().isForbidden());
        }

        mockMvc.perform(auth(get("/api/users"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)));
        mockMvc.perform(auth(get("/api/technicians"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        mockMvc.perform(auth(get("/api/technicians/team"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        mockMvc.perform(auth(patch("/api/technicians/{id}/availability", technician.getId()), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":false}"))
                .andExpect(status().isOk());
        mockMvc.perform(auth(post("/api/technicians"), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"New technician","email":"new-tech@example.test","specialization":"Network"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(auth(patch("/api/users/{id}/status", otherUser.getId()), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isOk());
        mockMvc.perform(auth(patch("/api/users/{id}/status", admin.getId()), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void registrationCannotElevateRoleAndDisabledAccountsCannotAuthenticate() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Registered","email":"registered@example.test","password":"test-password","role":"ADMIN"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"));
        assertEquals(
                UserRole.USER,
                userRepository.findByEmail("registered@example.test").orElseThrow().getRole()
        );

        User disabled = new User(
                "Disabled",
                "disabled@example.test",
                passwordEncoder.encode("test-password"),
                UserRole.USER
        );
        disabled.setEnabled(false);
        disabled = userRepository.saveAndFlush(disabled);
        String disabledToken = jwtService.generateToken(disabled);

        mockMvc.perform(auth(get("/api/incidents"), disabledToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Account is disabled"));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"disabled@example.test","password":"test-password"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void jwtSignatureExpiryAndDatabaseRoleAreEnforced() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(auth(get("/api/users"), "not-a-jwt"))
                .andExpect(status().isUnauthorized());

        String[] parts = jwtService.generateToken(admin).split("\\.");
        parts[2] = (parts[2].startsWith("A") ? "B" : "A") + parts[2].substring(1);
        mockMvc.perform(auth(get("/api/users"), String.join(".", parts)))
                .andExpect(status().isUnauthorized());

        Date now = new Date();
        String expiredToken = Jwts.builder()
                .subject(admin.getEmail())
                .claim("role", "ADMIN")
                .issuedAt(new Date(now.getTime() - 120_000))
                .expiration(new Date(now.getTime() - 60_000))
                .signWith(testSigningKey())
                .compact();
        mockMvc.perform(auth(get("/api/users"), expiredToken))
                .andExpect(status().isUnauthorized());

        String elevatedClaimToken = Jwts.builder()
                .subject(owner.getEmail())
                .claim("role", "ADMIN")
                .issuedAt(now)
                .expiration(new Date(now.getTime() + 60_000))
                .signWith(testSigningKey())
                .compact();
        mockMvc.perform(auth(get("/api/users"), elevatedClaimToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(get("/api/users"), jwtService.generateToken(admin)))
                .andExpect(status().isOk());
    }

    private User saveUser(String email, UserRole role) {
        return userRepository.saveAndFlush(new User(email, email, "test-password", role));
    }

    private Incident saveIncident(
            String title,
            String status,
            User incidentOwner,
            Technician assignedTechnician
    ) {
        Incident incident = new Incident(title, "Test incident", status, "MEDIUM", "NETWORK");
        incident.setOwner(incidentOwner);
        incident.setTechnician(assignedTechnician);
        return incidentRepository.saveAndFlush(incident);
    }

    private MockHttpServletRequestBuilder auth(
            MockHttpServletRequestBuilder request,
            User user
    ) {
        return auth(request, jwtService.generateToken(user));
    }

    private MockHttpServletRequestBuilder auth(
            MockHttpServletRequestBuilder request,
            String token
    ) {
        return request.header("Authorization", "Bearer " + token);
    }

    private SecretKey testSigningKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(testJwtSecret));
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

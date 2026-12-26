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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportControllerIntegrationTest {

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

    private User admin;
    private User user;
    private Technician tech;

    @BeforeEach
    void setUp() {
        clearRecords();
        admin = userRepository.saveAndFlush(new User("Admin", "report-admin@example.test", "test-password", UserRole.ADMIN));
        user = userRepository.saveAndFlush(new User("User", "report-user@example.test", "test-password", UserRole.USER));
        tech = technicianRepository.saveAndFlush(new Technician("Tech", "report-tech@example.test", "NETWORK"));

        Incident first = new Incident("Router down", "Floor 1", "ASSIGNED", "CRITICAL", "NETWORK");
        first.setOwner(user);
        first.setTechnician(tech);
        incidentRepository.saveAndFlush(first);

        Incident second = new Incident("Keyboard broken", "Desk 4", "OPEN", "LOW", "HARDWARE");
        second.setOwner(user);
        incidentRepository.saveAndFlush(second);
    }

    @AfterEach
    void tearDown() {
        clearRecords();
    }

    @Test
    void advancedReportsFilterByStatusPriorityCategoryAndTechnician() throws Exception {
        mockMvc.perform(auth(get("/api/reports/advanced")
                        .param("status", "ASSIGNED")
                        .param("priority", "CRITICAL")
                        .param("category", "NETWORK")
                        .param("technicianId", String.valueOf(tech.getId())), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Router down"));

        mockMvc.perform(auth(get("/api/reports/advanced")
                        .param("priority", "LOW")
                        .param("category", "HARDWARE"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Keyboard broken"));
    }

    @Test
    void advancedReportsRejectInvalidDateRangeAndNonAdmins() throws Exception {
        mockMvc.perform(auth(get("/api/reports/advanced")
                        .param("updatedFrom", "2026-12-26T00:00:00")
                        .param("updatedTo", "2026-12-25T00:00:00"), admin))
                .andExpect(status().isBadRequest());

        mockMvc.perform(auth(get("/api/reports/advanced"), user))
                .andExpect(status().isForbidden());
    }

    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, User actor) {
        return request.header("Authorization", "Bearer " + jwtService.generateToken(actor));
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

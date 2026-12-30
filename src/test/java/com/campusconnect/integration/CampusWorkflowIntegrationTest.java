package com.campusconnect.integration;

import com.campusconnect.entity.Administrator;
import com.campusconnect.entity.User;
import com.campusconnect.entity.enums.Enums.Role;
import com.campusconnect.repository.AdministratorRepository;
import com.campusconnect.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CampusWorkflowIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private UserRepository userRepository;
    @Autowired private AdministratorRepository adminRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String adminToken;

    @BeforeEach
    void setupAdmin() throws Exception {
        if (userRepository.findByEmailIgnoreCase("testadmin@campusconnect.test").isEmpty()) {
            User u = new User();
            u.setEmail("testadmin@campusconnect.test");
            u.setFullName("Test Admin");
            u.setRole(Role.ADMIN);
            u.setPasswordHash(passwordEncoder.encode("AdminPass123!"));
            u.setActive(true);
            u = userRepository.save(u);
            Administrator a = new Administrator();
            a.setUser(u); a.setAdminCode("ADM-TEST");
            adminRepository.save(a);
        }
        String res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("email", "testadmin@campusconnect.test", "password", "AdminPass123!"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        adminToken = mapper.readTree(res).path("data").path("accessToken").asText();
    }

    @Test
    void unauthenticatedRequestsToProtectedApisReturn401() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/student"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/admin/students"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentRegistrationLoginRbacAndCalculatorWorkflow() throws Exception {
        // Register student
        String regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "fullName", "Integration Student",
                                "email", "int.student@campusconnect.test",
                                "password", "StudentPass123!",
                                "rollNumber", "INT2026-01"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.user.role").value("STUDENT"))
                .andReturn().getResponse().getContentAsString();
        String studentToken = mapper.readTree(regRes).path("data").path("accessToken").asText();

        // Duplicate roll number rejected with 409
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "fullName", "Dup Student",
                                "email", "dup.student@campusconnect.test",
                                "password", "StudentPass123!",
                                "rollNumber", "INT2026-01"
                        ))))
                .andExpect(status().isConflict());

        // Student CANNOT access admin endpoints (403)
        mockMvc.perform(get("/api/v1/admin/students")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Student CAN access own dashboard & attendance calculator
        mockMvc.perform(get("/api/v1/dashboard/student")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.student.rollNumber").value("INT2026-01"));

        mockMvc.perform(get("/api/v1/academic/attendance/calculator?attended=11&total=16&target=75")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.classesNeeded").value(4));

        // AI assistant honestly reports unconfigured when AI_API_KEY is absent
        mockMvc.perform(get("/api/v1/tools/ai/status")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.configured").value(false));

        // Admin CAN access admin endpoints & create + edit department
        String deptRes = mockMvc.perform(post("/api/v1/admin/departments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "code", "TESTD",
                                "name", "Test Engineering",
                                "headOfDepartment", "Dr. Tester"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("TESTD"))
                .andReturn().getResponse().getContentAsString();
        long deptId = mapper.readTree(deptRes).path("data").path("id").asLong();

        mockMvc.perform(put("/api/v1/admin/departments/" + deptId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "code", "TESTD",
                                "name", "Test Engineering Updated",
                                "headOfDepartment", "Dr. Updated"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Test Engineering Updated"));

        // Admin creates event -> Student registers -> QR PNG generated
        String evtRes = mockMvc.perform(post("/api/v1/campus/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "title", "Test Hackathon",
                                "description", "Testing event flow",
                                "category", "TECHNICAL",
                                "venue", "Hall 1",
                                "eventDate", "2027-01-15T10:00:00"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long eventId = mapper.readTree(evtRes).path("data").path("id").asLong();

        String regEvtRes = mockMvc.perform(post("/api/v1/campus/events/" + eventId + "/register")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode regNode = mapper.readTree(regEvtRes).path("data");
        long regId = regNode.path("registrationId").asLong();

        mockMvc.perform(get("/api/v1/campus/events/registrations/" + regId + "/qr")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG));
    }

    @Test
    void publicStatsAndContactFormWork() throws Exception {
        mockMvc.perform(get("/api/v1/public/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(post("/api/v1/public/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "name", "Visitor",
                                "email", "visitor@example.com",
                                "subject", "Demo Inquiry",
                                "message", "Hello from integration test"
                        ))))
                .andExpect(status().isCreated());
    }
}

package com.example.scheduling.controller;

import com.example.scheduling.domain.ContractType;
import com.example.scheduling.dto.request.CreateEmployeeRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for EmployeeController.
 *
 * <p>Tests the full HTTP request/response cycle including:</p>
 * <ul>
 *   <li>JSON serialization/deserialization</li>
 *   <li>Input validation</li>
 *   <li>Error handling</li>
 *   <li>Seed data availability</li>
 * </ul>
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Employee API Integration Tests")
class EmployeeControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Nested
    @DisplayName("GET /employees")
    class GetAllEmployees {

        @Test
        @DisplayName("Should return all seed employees")
        void shouldReturnAllSeedEmployees() throws Exception {
            mockMvc.perform(get("/employees")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))))
                .andExpect(jsonPath("$[?(@.id == 'emp-01')].name", contains("Alice Johnson")))
                .andExpect(jsonPath("$[?(@.id == 'emp-02')].name", contains("Bob Smith")))
                .andExpect(jsonPath("$[?(@.id == 'emp-03')].name", contains("Carol White")))
                .andExpect(jsonPath("$[?(@.id == 'emp-04')].name", contains("David Brown")))
                .andExpect(jsonPath("$[?(@.id == 'emp-05')].name", contains("Eva Martinez")));
        }
    }

    @Nested
    @DisplayName("GET /employees/{id}")
    class GetEmployee {

        @Test
        @DisplayName("Should return employee by ID")
        void shouldReturnEmployeeById() throws Exception {
            mockMvc.perform(get("/employees/emp-01")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("emp-01"))
                .andExpect(jsonPath("$.name").value("Alice Johnson"))
                .andExpect(jsonPath("$.contractType").value("FULL_TIME"))
                .andExpect(jsonPath("$.maxWeeklyHours").value(40))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("SUPERVISOR", "FIRST_AID")));
        }

        @Test
        @DisplayName("Should return 404 for non-existent employee")
        void shouldReturn404ForNonExistentEmployee() throws Exception {
            mockMvc.perform(get("/employees/non-existent")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message", containsString("not found")));
        }
    }

    @Nested
    @DisplayName("POST /employees")
    class CreateEmployee {

        @Test
        @DisplayName("Should create employee with valid data")
        void shouldCreateEmployeeWithValidData() throws Exception {
            String uniqueEmail = "test.employee." + System.currentTimeMillis() + "@example.com";
            String request = String.format("""
                {
                    "name": "Test Employee",
                    "email": "%s",
                    "contractType": "FULL_TIME",
                    "maxWeeklyHours": 40,
                    "skills": ["FIRST_AID"],
                    "availabilityWindows": {
                        "MONDAY": [{"startTime": "08:00", "endTime": "17:00"}]
                    }
                }
                """, uniqueEmail);

            mockMvc.perform(post("/employees")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Test Employee"))
                .andExpect(jsonPath("$.id").isNotEmpty());
        }

        @Test
        @DisplayName("Should reject employee with missing name")
        void shouldRejectEmployeeWithMissingName() throws Exception {
            String invalidRequest = """
                {
                    "email": "test@example.com",
                    "contractType": "FULL_TIME",
                    "maxWeeklyHours": 40,
                    "skills": []
                }
                """;

            mockMvc.perform(post("/employees")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(invalidRequest))
                .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Should reject employee with invalid email")
        void shouldRejectEmployeeWithInvalidEmail() throws Exception {
            String invalidRequest = """
                {
                    "name": "Test",
                    "email": "not-an-email",
                    "contractType": "FULL_TIME",
                    "maxWeeklyHours": 40,
                    "skills": []
                }
                """;

            mockMvc.perform(post("/employees")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(invalidRequest))
                .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("GET /employees/{id}/schedule")
    class GetEmployeeSchedule {

        @Test
        @DisplayName("Should return employee schedule for valid week")
        void shouldReturnEmployeeScheduleForValidWeek() throws Exception {
            mockMvc.perform(get("/employees/emp-01/schedule")
                    .param("week", "2026-W14")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
        }

        @Test
        @DisplayName("Should return 404 for non-existent employee schedule")
        void shouldReturn404ForNonExistentEmployeeSchedule() throws Exception {
            mockMvc.perform(get("/employees/non-existent/schedule")
                    .param("week", "2026-W14")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
        }
    }
}


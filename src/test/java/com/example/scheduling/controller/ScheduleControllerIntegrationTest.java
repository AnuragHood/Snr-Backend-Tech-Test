package com.example.scheduling.controller;

import com.example.scheduling.repository.AssignmentRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for ScheduleController.
 *
 * <p>Tests the full HTTP request/response cycle for schedule operations including:</p>
 * <ul>
 *   <li>Schedule CRUD operations</li>
 *   <li>Assignment creation with business rule validation</li>
 *   <li>Conflict detection</li>
 *   <li>Auto-assign functionality</li>
 * </ul>
 *
 * <p>These tests replicate the scenarios from test-api.ps1 in an automated fashion.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Schedule API Integration Tests")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ScheduleControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;


    @Autowired
    private AssignmentRepository assignmentRepository;

    @BeforeEach
    void setUp() {
        // Clear assignments before each test for isolation
        assignmentRepository.deleteByScheduleId("sch-01");
    }

    @Nested
    @DisplayName("GET /schedules")
    class GetAllSchedules {

        @Test
        @DisplayName("Should return all schedules")
        void shouldReturnAllSchedules() throws Exception {
            mockMvc.perform(get("/schedules")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[?(@.id == 'sch-01')].name", contains("Week 14 Schedule")));
        }
    }

    @Nested
    @DisplayName("GET /schedules/{id}")
    class GetSchedule {

        @Test
        @DisplayName("Should return schedule with shifts and assignments")
        void shouldReturnScheduleWithDetails() throws Exception {
            mockMvc.perform(get("/schedules/sch-01")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("sch-01"))
                .andExpect(jsonPath("$.name").value("Week 14 Schedule"))
                .andExpect(jsonPath("$.shifts", hasSize(5)))
                .andExpect(jsonPath("$.startDate").value("2026-03-30"))
                .andExpect(jsonPath("$.endDate").value("2026-04-05"));
        }

        @Test
        @DisplayName("Should return 404 for non-existent schedule")
        void shouldReturn404ForNonExistentSchedule() throws Exception {
            mockMvc.perform(get("/schedules/non-existent")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        }
    }

    @Nested
    @DisplayName("POST /schedules")
    class CreateSchedule {

        @Test
        @DisplayName("Should create schedule with valid data")
        void shouldCreateScheduleWithValidData() throws Exception {
            String request = """
                {
                    "name": "Test Schedule",
                    "startDate": "2026-04-06",
                    "endDate": "2026-04-12",
                    "shiftIds": []
                }
                """;

            mockMvc.perform(post("/schedules")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Test Schedule"))
                .andExpect(jsonPath("$.id").isNotEmpty());
        }
    }

    @Nested
    @DisplayName("POST /schedules/{id}/assign - Business Rule Validation")
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    class AssignEmployee {

        @Test
        @Order(1)
        @DisplayName("Should create valid assignment (emp-01 has SUPERVISOR for shf-03)")
        void shouldCreateValidAssignment() throws Exception {
            String request = """
                {
                    "employeeId": "emp-01",
                    "shiftId": "shf-03"
                }
                """;

            mockMvc.perform(post("/schedules/sch-01/assign")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employeeId").value("emp-01"))
                .andExpect(jsonPath("$.shiftId").value("shf-03"))
                .andExpect(jsonPath("$.scheduleId").value("sch-01"));
        }

        @Test
        @Order(2)
        @DisplayName("SCENARIO A: Should reject OVERLAP violation (shf-01 overlaps with shf-03)")
        void shouldRejectOverlapViolation() throws Exception {
            // First, create the valid assignment
            String validRequest = """
                {
                    "employeeId": "emp-01",
                    "shiftId": "shf-03"
                }
                """;
            mockMvc.perform(post("/schedules/sch-01/assign")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validRequest));

            // Now try overlapping assignment - shf-01 (Mon 06:00-14:00) overlaps with shf-03 (Mon 08:00-16:00)
            String overlapRequest = """
                {
                    "employeeId": "emp-01",
                    "shiftId": "shf-01"
                }
                """;

            mockMvc.perform(post("/schedules/sch-01/assign")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(overlapRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[?(@.rule == 'OVERLAP')]").exists())
                .andExpect(jsonPath("$.violations[0].severity").value("ERROR"));
        }

        @Test
        @Order(3)
        @DisplayName("SCENARIO B: Should reject REST_VIOLATION (8 hours rest instead of 11)")
        void shouldRejectRestViolation() throws Exception {
            // Assign emp-02 to shf-02 (Mon 14:00-22:00)
            String firstRequest = """
                {
                    "employeeId": "emp-02",
                    "shiftId": "shf-02"
                }
                """;
            mockMvc.perform(post("/schedules/sch-01/assign")
                .contentType(MediaType.APPLICATION_JSON)
                .content(firstRequest))
                .andExpect(status().isCreated());

            // Try to assign emp-02 to shf-04 (Tue 06:00-14:00) - only 8 hours rest
            String restViolationRequest = """
                {
                    "employeeId": "emp-02",
                    "shiftId": "shf-04"
                }
                """;

            mockMvc.perform(post("/schedules/sch-01/assign")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(restViolationRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[?(@.rule == 'REST_VIOLATION')]").exists())
                .andExpect(jsonPath("$.violations[0].severity").value("ERROR"));
        }

        @Test
        @Order(4)
        @DisplayName("SCENARIO C: Should reject SKILL_MISMATCH (emp-03 lacks FORKLIFT_CERTIFIED)")
        void shouldRejectSkillMismatch() throws Exception {
            // emp-03 has only FIRST_AID, shf-01 requires FORKLIFT_CERTIFIED
            String request = """
                {
                    "employeeId": "emp-03",
                    "shiftId": "shf-01"
                }
                """;

            mockMvc.perform(post("/schedules/sch-01/assign")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[?(@.rule == 'SKILL_MISMATCH')]").exists())
                .andExpect(jsonPath("$.violations[0].severity").value("ERROR"))
                .andExpect(jsonPath("$.violations[0].affectedEmployeeId").value("emp-03"));
        }

        @Test
        @DisplayName("Should reject assignment for non-existent employee")
        void shouldRejectNonExistentEmployee() throws Exception {
            String request = """
                {
                    "employeeId": "non-existent",
                    "shiftId": "shf-01"
                }
                """;

            mockMvc.perform(post("/schedules/sch-01/assign")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(request))
                .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("Should reject assignment for non-existent shift")
        void shouldRejectNonExistentShift() throws Exception {
            String request = """
                {
                    "employeeId": "emp-01",
                    "shiftId": "non-existent"
                }
                """;

            mockMvc.perform(post("/schedules/sch-01/assign")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(request))
                .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("DELETE /schedules/{id}/assign")
    class RemoveAssignment {

        @Test
        @DisplayName("Should remove existing assignment")
        void shouldRemoveExistingAssignment() throws Exception {
            // First create an assignment
            String createRequest = """
                {
                    "employeeId": "emp-04",
                    "shiftId": "shf-01"
                }
                """;
            mockMvc.perform(post("/schedules/sch-01/assign")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createRequest))
                .andExpect(status().isCreated());

            // Now remove it
            String deleteRequest = """
                {
                    "employeeId": "emp-04",
                    "shiftId": "shf-01"
                }
                """;

            mockMvc.perform(delete("/schedules/sch-01/assign")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(deleteRequest))
                .andExpect(status().isNoContent());
        }

        @Test
        @DisplayName("Should return 404 when removing non-existent assignment")
        void shouldReturn404ForNonExistentAssignment() throws Exception {
            String request = """
                {
                    "employeeId": "emp-01",
                    "shiftId": "shf-99"
                }
                """;

            mockMvc.perform(delete("/schedules/sch-01/assign")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(request))
                .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("GET /schedules/{id}/conflicts")
    class GetConflicts {

        @Test
        @DisplayName("SCENARIO D: Should detect UNDERSTAFFED warnings")
        void shouldDetectUnderstaffedWarnings() throws Exception {
            // With no assignments, all shifts should be understaffed
            mockMvc.perform(get("/schedules/sch-01/conflicts")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scheduleId").value("sch-01"))
                .andExpect(jsonPath("$.evaluatedAt").isNotEmpty())
                .andExpect(jsonPath("$.totalViolations").value(greaterThan(0)))
                .andExpect(jsonPath("$.violations[?(@.rule == 'UNDERSTAFFED')]").exists())
                .andExpect(jsonPath("$.violations[?(@.rule == 'UNDERSTAFFED')].severity", everyItem(is("WARNING"))));
        }

        @Test
        @DisplayName("Should return correct conflict response format")
        void shouldReturnCorrectConflictFormat() throws Exception {
            mockMvc.perform(get("/schedules/sch-01/conflicts")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scheduleId").exists())
                .andExpect(jsonPath("$.evaluatedAt").exists())
                .andExpect(jsonPath("$.totalViolations").exists())
                .andExpect(jsonPath("$.violations").isArray())
                .andExpect(jsonPath("$.violations[*].rule").exists())
                .andExpect(jsonPath("$.violations[*].severity").exists())
                .andExpect(jsonPath("$.violations[*].message").exists())
                .andExpect(jsonPath("$.violations[*].affectedShiftIds").exists());
        }
    }

    @Nested
    @DisplayName("POST /schedules/{id}/auto-assign")
    class AutoAssign {

        @Test
        @DisplayName("Should auto-assign employees to understaffed shifts")
        void shouldAutoAssignEmployees() throws Exception {
            // Verify schedule exists before running auto-assign
            mockMvc.perform(get("/schedules/sch-01")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

            // Run auto-assign
            mockMvc.perform(post("/schedules/sch-01/auto-assign")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignments").isArray())
                .andExpect(jsonPath("$.assignments", hasSize(greaterThan(0))));
        }

        @Test
        @DisplayName("Should respect all business rules during auto-assign")
        void shouldRespectBusinessRulesInAutoAssign() throws Exception {
            // Run auto-assign
            mockMvc.perform(post("/schedules/sch-01/auto-assign")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

            // Check conflicts - should have no ERROR violations after auto-assign
            mockMvc.perform(get("/schedules/sch-01/conflicts")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.violations[?(@.severity == 'ERROR')]").isEmpty());
        }

        @Test
        @DisplayName("Should return 404 for auto-assign on non-existent schedule")
        void shouldReturn404ForNonExistentSchedule() throws Exception {
            mockMvc.perform(post("/schedules/non-existent/auto-assign")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
        }
    }
}


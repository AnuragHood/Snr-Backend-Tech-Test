package com.example.scheduling.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for ShiftController.
 *
 * <p>Tests the full HTTP request/response cycle for shift operations.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Shift API Integration Tests")
class ShiftControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;


    @Nested
    @DisplayName("GET /shifts")
    class GetAllShifts {

        @Test
        @DisplayName("Should return all seed shifts")
        void shouldReturnAllSeedShifts() throws Exception {
            mockMvc.perform(get("/shifts")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))))
                .andExpect(jsonPath("$[?(@.id == 'shf-01')]").exists())
                .andExpect(jsonPath("$[?(@.id == 'shf-02')]").exists())
                .andExpect(jsonPath("$[?(@.id == 'shf-03')]").exists())
                .andExpect(jsonPath("$[?(@.id == 'shf-04')]").exists())
                .andExpect(jsonPath("$[?(@.id == 'shf-05')]").exists());
        }

        @Test
        @DisplayName("Should filter shifts by schedule ID")
        void shouldFilterShiftsByScheduleId() throws Exception {
            mockMvc.perform(get("/shifts")
                    .param("scheduleId", "sch-01")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)));
        }

        @Test
        @DisplayName("Should return 404 for non-existent schedule")
        void shouldReturn404ForNonExistentSchedule() throws Exception {
            mockMvc.perform(get("/shifts")
                    .param("scheduleId", "non-existent")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("GET /shifts/{id}")
    class GetShift {

        @Test
        @DisplayName("Should return shift by ID with correct structure")
        void shouldReturnShiftById() throws Exception {
            mockMvc.perform(get("/shifts/shf-01")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("shf-01"))
                .andExpect(jsonPath("$.location").value("Warehouse A"))
                .andExpect(jsonPath("$.requiredHeadcount").value(2))
                .andExpect(jsonPath("$.requiredSkills", contains("FORKLIFT_CERTIFIED")))
                .andExpect(jsonPath("$.startDatetime").value("2026-03-30T06:00:00"))
                .andExpect(jsonPath("$.endDatetime").value("2026-03-30T14:00:00"));
        }

        @Test
        @DisplayName("Should return overnight shift correctly")
        void shouldReturnOvernightShiftCorrectly() throws Exception {
            // shf-05 is an overnight shift (Tue 22:00 - Wed 06:00)
            mockMvc.perform(get("/shifts/shf-05")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("shf-05"))
                .andExpect(jsonPath("$.location").value("Warehouse B"))
                .andExpect(jsonPath("$.startDatetime").value("2026-03-31T22:00:00"))
                .andExpect(jsonPath("$.endDatetime").value("2026-04-01T06:00:00"));
        }

        @Test
        @DisplayName("Should return 404 for non-existent shift")
        void shouldReturn404ForNonExistentShift() throws Exception {
            mockMvc.perform(get("/shifts/non-existent")
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        }
    }

    @Nested
    @DisplayName("POST /shifts")
    class CreateShift {

        @Test
        @DisplayName("Should create shift with valid data")
        void shouldCreateShiftWithValidData() throws Exception {
            String request = """
                {
                    "startDatetime": "2026-04-06T08:00:00",
                    "endDatetime": "2026-04-06T16:00:00",
                    "location": "Test Location",
                    "requiredHeadcount": 3,
                    "requiredSkills": ["FIRST_AID", "SUPERVISOR"]
                }
                """;

            mockMvc.perform(post("/shifts")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.location").value("Test Location"))
                .andExpect(jsonPath("$.requiredHeadcount").value(3))
                .andExpect(jsonPath("$.id").isNotEmpty());
        }

        @Test
        @DisplayName("Should create overnight shift")
        void shouldCreateOvernightShift() throws Exception {
            String request = """
                {
                    "startDatetime": "2026-04-06T22:00:00",
                    "endDatetime": "2026-04-07T06:00:00",
                    "location": "Night Shift Location",
                    "requiredHeadcount": 1,
                    "requiredSkills": []
                }
                """;

            mockMvc.perform(post("/shifts")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.startDatetime").value("2026-04-06T22:00:00"))
                .andExpect(jsonPath("$.endDatetime").value("2026-04-07T06:00:00"));
        }

        @Test
        @DisplayName("Should reject shift with end before start")
        void shouldRejectShiftWithEndBeforeStart() throws Exception {
            String request = """
                {
                    "startDatetime": "2026-04-06T16:00:00",
                    "endDatetime": "2026-04-06T08:00:00",
                    "location": "Test Location",
                    "requiredHeadcount": 1,
                    "requiredSkills": []
                }
                """;

            mockMvc.perform(post("/shifts")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(request))
                .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Should reject shift with zero headcount")
        void shouldRejectShiftWithZeroHeadcount() throws Exception {
            String request = """
                {
                    "startDatetime": "2026-04-06T08:00:00",
                    "endDatetime": "2026-04-06T16:00:00",
                    "location": "Test Location",
                    "requiredHeadcount": 0,
                    "requiredSkills": []
                }
                """;

            mockMvc.perform(post("/shifts")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(request))
                .andExpect(status().isBadRequest());
        }
    }
}


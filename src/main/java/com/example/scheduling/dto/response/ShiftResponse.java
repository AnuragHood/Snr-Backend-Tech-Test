package com.example.scheduling.dto.response;

import com.example.scheduling.domain.Shift;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for shift data.
 * 
 * <h3>Example JSON:</h3>
 * <pre>{@code
 * {
 *   "id": "shf-01",
 *   "startDatetime": "2026-03-30T06:00:00",
 *   "endDatetime": "2026-03-30T14:00:00",
 *   "location": "Warehouse A",
 *   "requiredHeadcount": 2,
 *   "requiredSkills": ["FORKLIFT_CERTIFIED"],
 *   "durationMinutes": 480
 * }
 * }</pre>
 */
@Value
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ShiftResponse {
    
    String id;
    
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    LocalDateTime startDatetime;
    
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    LocalDateTime endDatetime;
    
    String location;
    int requiredHeadcount;
    List<String> requiredSkills;
    
    /**
     * Duration of the shift in minutes (computed field).
     */
    long durationMinutes;
    
    /**
     * Creates a ShiftResponse from a Shift entity.
     * 
     * @param shift the shift entity
     * @return the response DTO
     */
    public static ShiftResponse fromEntity(Shift shift) {
        return ShiftResponse.builder()
            .id(shift.getId())
            .startDatetime(shift.getStartDatetime())
            .endDatetime(shift.getEndDatetime())
            .location(shift.getLocation())
            .requiredHeadcount(shift.getRequiredHeadcount())
            .requiredSkills(shift.getRequiredSkills())
            .durationMinutes(shift.getDuration().toMinutes())
            .build();
    }
}


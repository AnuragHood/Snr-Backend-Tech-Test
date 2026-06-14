package com.example.scheduling.service;

import com.example.scheduling.domain.Schedule;
import com.example.scheduling.domain.Shift;
import com.example.scheduling.dto.request.CreateShiftRequest;
import com.example.scheduling.exception.ScheduleNotFoundException;
import com.example.scheduling.exception.ShiftNotFoundException;
import com.example.scheduling.repository.ScheduleRepository;
import com.example.scheduling.repository.ShiftRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * Service for managing shift operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShiftService {

    private final ShiftRepository shiftRepository;
    private final ScheduleRepository scheduleRepository;

    public Shift createShift(CreateShiftRequest request) {
        log.info("Creating shift: location={}", request.getLocation());

        Shift shift = Shift.builder()
            .startDatetime(request.getStartDatetime())
            .endDatetime(request.getEndDatetime())
            .location(request.getLocation())
            .requiredHeadcount(request.getRequiredHeadcount())
            .requiredSkills(request.getRequiredSkills())
            .build();

        Shift saved = shiftRepository.save(shift);
        log.info("Shift created: id={}", saved.getId());
        return saved;
    }

    public Shift getShift(String id) {
        return shiftRepository.findById(id)
            .orElseThrow(() -> new ShiftNotFoundException(id));
    }

    public List<Shift> getAllShifts() {
        return shiftRepository.findAll();
    }

    public List<Shift> getShiftsByScheduleId(String scheduleId) {
        Schedule schedule = scheduleRepository.findById(scheduleId)
            .orElseThrow(() -> new ScheduleNotFoundException(scheduleId));

        List<String> shiftIds = schedule.getShiftIds();
        if (shiftIds == null || shiftIds.isEmpty()) {
            return Collections.emptyList();
        }
        return shiftRepository.findAllByIdIn(shiftIds);
    }

    public boolean shiftExists(String id) {
        return shiftRepository.existsById(id);
    }
}


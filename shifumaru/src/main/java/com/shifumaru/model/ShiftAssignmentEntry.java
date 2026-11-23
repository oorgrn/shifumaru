package com.shifumaru.model;

import java.time.LocalDate;
import java.time.LocalTime;

public record ShiftAssignmentEntry(
        long userId,
        String displayName,
        LocalDate workDate,
        String shiftType,
        LocalTime startTime,
        LocalTime endTime) {
}
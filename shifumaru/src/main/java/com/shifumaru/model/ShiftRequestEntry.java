package com.shifumaru.model;

import java.time.LocalDate;
import java.time.LocalTime;

public record ShiftRequestEntry(
        long requestEntryId,
        long userId,
        boolean leaderFlag,
        LocalDate workDate,
        String preferenceType,
        LocalTime startTime,
        LocalTime endTime) {
}
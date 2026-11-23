package com.shifumaru.model;

import java.time.LocalTime;

public record ScheduleSlotEntry(
        String shiftType,
        String displayName,
        LocalTime startTime,
        LocalTime endTime,
        boolean shortage) {
}

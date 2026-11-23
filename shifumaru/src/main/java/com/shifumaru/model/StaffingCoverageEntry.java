package com.shifumaru.model;

import java.time.LocalDate;
import java.time.LocalTime;

public record StaffingCoverageEntry(
        long id,
        LocalDate workDate,
        LocalTime startTime,
        LocalTime endTime,
        int requiredCount,
        int requiredLeaderCount) {
}
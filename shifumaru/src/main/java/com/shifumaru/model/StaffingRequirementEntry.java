package com.shifumaru.model;

import java.time.LocalDate;

public record StaffingRequirementEntry(
        LocalDate workDate,
        String templateType,
        int requiredCount,
        int leaderRequiredCount) {
}

package com.shifumaru.model;

import java.time.LocalDate;

public record ScheduleDraftEntry(
        long id,
        LocalDate periodStart,
        LocalDate periodEnd) {
}
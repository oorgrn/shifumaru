package com.shifumaru.model;

public record StaffEntry(
        String loginId,
        String displayName,
        boolean leaderFlag) {
}
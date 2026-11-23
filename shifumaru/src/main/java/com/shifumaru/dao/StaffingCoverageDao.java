package com.shifumaru.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import com.shifumaru.model.StaffingCoverageEntry;

public class StaffingCoverageDao {

    public static void save(
            LocalDate workDate,
            LocalTime startTime,
            LocalTime endTime,
            int requiredCount,
            int requiredLeaderCount) throws SQLException {

        if (!startTime.isBefore(endTime)) {
            throw new SQLException("終了時刻は開始時刻より後にしてください。");
        }

        if (requiredCount < 0
                || requiredLeaderCount < 0
                || requiredLeaderCount > requiredCount) {
            throw new SQLException("必要人数を確認してください。");
        }

        String updateSql = """
            UPDATE staffing_coverage_requirements
            SET start_time = ?,
                end_time = ?,
                required_count = ?,
                required_leader_count = ?
            WHERE work_date = ?
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement update =
                     connection.prepareStatement(updateSql)) {

            update.setTime(1, java.sql.Time.valueOf(startTime));
            update.setTime(2, java.sql.Time.valueOf(endTime));
            update.setInt(3, requiredCount);
            update.setInt(4, requiredLeaderCount);
            update.setDate(5, java.sql.Date.valueOf(workDate));

            if (update.executeUpdate() == 0) {
                String insertSql = """
                    INSERT INTO staffing_coverage_requirements
                        (work_date, start_time, end_time,
                         required_count, required_leader_count)
                    VALUES (?, ?, ?, ?, ?)
                    """;

                try (PreparedStatement insert =
                             connection.prepareStatement(insertSql)) {
                    insert.setDate(1, java.sql.Date.valueOf(workDate));
                    insert.setTime(2, java.sql.Time.valueOf(startTime));
                    insert.setTime(3, java.sql.Time.valueOf(endTime));
                    insert.setInt(4, requiredCount);
                    insert.setInt(5, requiredLeaderCount);
                    insert.executeUpdate();
                }
            }
        }
    }
    public static void saveInterval(
            long id,
            LocalDate workDate,
            LocalTime startTime,
            LocalTime endTime,
            int requiredCount,
            int requiredLeaderCount) throws SQLException {

        if (!startTime.isBefore(endTime)) {
            throw new SQLException("終了時刻は開始時刻より後にしてください。");
        }

        if (requiredCount < 0
                || requiredLeaderCount < 0
                || requiredLeaderCount > requiredCount) {
            throw new SQLException("必要人数を確認してください。");
        }

        if (id > 0) {
            String updateSql = """
                UPDATE staffing_coverage_requirements
                SET start_time = ?,
                    end_time = ?,
                    required_count = ?,
                    required_leader_count = ?
                WHERE id = ?
                """;

            try (Connection connection = Database.getConnection();
                 PreparedStatement statement =
                         connection.prepareStatement(updateSql)) {

                statement.setTime(1, java.sql.Time.valueOf(startTime));
                statement.setTime(2, java.sql.Time.valueOf(endTime));
                statement.setInt(3, requiredCount);
                statement.setInt(4, requiredLeaderCount);
                statement.setLong(5, id);

                if (statement.executeUpdate() == 0) {
                    throw new SQLException("変更する時間帯が見つかりません。");
                }
            }
        } else {
            String insertSql = """
                INSERT INTO staffing_coverage_requirements
                    (work_date, start_time, end_time,
                     required_count, required_leader_count)
                VALUES (?, ?, ?, ?, ?)
                """;

            try (Connection connection = Database.getConnection();
                 PreparedStatement statement =
                         connection.prepareStatement(insertSql)) {

                statement.setDate(1, java.sql.Date.valueOf(workDate));
                statement.setTime(2, java.sql.Time.valueOf(startTime));
                statement.setTime(3, java.sql.Time.valueOf(endTime));
                statement.setInt(4, requiredCount);
                statement.setInt(5, requiredLeaderCount);
                statement.executeUpdate();
            }
        }
    }
    public static Map<LocalDate, StaffingCoverageEntry> findForPeriod(
            LocalDate periodStart, LocalDate periodEnd) throws SQLException {

        Map<LocalDate, StaffingCoverageEntry> entries = new HashMap<>();

        for (StaffingCoverageEntry entry :
                findIntervalsForPeriod(periodStart, periodEnd)) {
            entries.put(entry.workDate(), entry);
        }

        return entries;
    }

    public static List<StaffingCoverageEntry> findIntervalsForPeriod(
            LocalDate periodStart, LocalDate periodEnd) throws SQLException {

        String sql = """
            SELECT id, work_date, start_time, end_time,
                   required_count, required_leader_count
            FROM staffing_coverage_requirements
            WHERE work_date BETWEEN ? AND ?
            ORDER BY work_date, start_time
            """;

        List<StaffingCoverageEntry> entries = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, java.sql.Date.valueOf(periodStart));
            statement.setDate(2, java.sql.Date.valueOf(periodEnd));

            try (java.sql.ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    LocalDate date =
                            result.getDate("work_date").toLocalDate();

                    entries.add(new StaffingCoverageEntry(
                            result.getLong("id"),
                            date,
                            result.getTime("start_time").toLocalTime(),
                            result.getTime("end_time").toLocalTime(),
                            result.getInt("required_count"),
                            result.getInt("required_leader_count")));
                }
            }
        }

        return entries;
    }
    private record AssignedTime(
            LocalTime startTime,
            LocalTime endTime,
            boolean leader) {
    }
    
    public static List<String> findShortageWarnings(
            long scheduleId,
            LocalDate periodStart,
            LocalDate periodEnd) throws SQLException {

        List<StaffingCoverageEntry> requirements =
                findIntervalsForPeriod(periodStart, periodEnd);

        Map<LocalDate, List<AssignedTime>> assignedByDate = new HashMap<>();

        String sql = """
            SELECT a.work_date, a.start_time, a.end_time, u.leader_flag
            FROM shift_assignments a
            JOIN users u ON a.user_id = u.id
            WHERE a.schedule_id = ?
              AND a.work_date BETWEEN ? AND ?
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, scheduleId);
            statement.setDate(2, java.sql.Date.valueOf(periodStart));
            statement.setDate(3, java.sql.Date.valueOf(periodEnd));

            try (java.sql.ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    LocalDate date =
                            result.getDate("work_date").toLocalDate();

                    assignedByDate
                            .computeIfAbsent(date, key -> new ArrayList<>())
                            .add(new AssignedTime(
                                    result.getTime("start_time").toLocalTime(),
                                    result.getTime("end_time").toLocalTime(),
                                    result.getBoolean("leader_flag")));
                }
            }
        }

        List<String> warnings = new ArrayList<>();
        TreeSet<LocalDate> workDates = new TreeSet<>();

        for (StaffingCoverageEntry requirement : requirements) {
            workDates.add(requirement.workDate());
        }

        for (LocalDate date : workDates) {
            List<StaffingCoverageEntry> dailyRequirements =
                    new ArrayList<>();

            for (StaffingCoverageEntry requirement : requirements) {
                if (requirement.workDate().equals(date)) {
                    dailyRequirements.add(requirement);
                }
            }

            List<AssignedTime> assigned =
                    assignedByDate.getOrDefault(date, List.of());

            TreeSet<LocalTime> boundaries = new TreeSet<>();

            for (StaffingCoverageEntry requirement : dailyRequirements) {
                boundaries.add(requirement.startTime());
                boundaries.add(requirement.endTime());
            }

            LocalTime earliest = boundaries.first();
            LocalTime latest = boundaries.last();

            for (AssignedTime shift : assigned) {
                if (shift.startTime().isAfter(earliest)
                        && shift.startTime().isBefore(latest)) {
                    boundaries.add(shift.startTime());
                }
                if (shift.endTime().isAfter(earliest)
                        && shift.endTime().isBefore(latest)) {
                    boundaries.add(shift.endTime());
                }
            }

            List<LocalTime> times = new ArrayList<>(boundaries);

            for (int i = 0; i < times.size() - 1; i++) {
                LocalTime segmentStart = times.get(i);
                LocalTime segmentEnd = times.get(i + 1);

                int requiredCount = 0;
                int requiredLeaderCount = 0;

                // この時間帯に重なっている設定行の必要人数を合計する
                for (StaffingCoverageEntry requirement : dailyRequirements) {
                    boolean coversSegment =
                            !requirement.startTime().isAfter(segmentStart)
                            && !requirement.endTime().isBefore(segmentEnd);

                    if (coversSegment) {
                        requiredCount += requirement.requiredCount();
                        requiredLeaderCount +=
                                requirement.requiredLeaderCount();
                    }
                }

                if (requiredCount == 0 && requiredLeaderCount == 0) {
                    continue;
                }

                int staffCount = 0;
                int leaderCount = 0;

                for (AssignedTime shift : assigned) {
                    boolean coversSegment =
                            !shift.startTime().isAfter(segmentStart)
                            && !shift.endTime().isBefore(segmentEnd);

                    if (coversSegment) {
                        staffCount++;
                        if (shift.leader()) {
                            leaderCount++;
                        }
                    }
                }

                if (staffCount < requiredCount) {
                    warnings.add(date + " " + segmentStart + "～" + segmentEnd
                            + "：スタッフが"
                            + (requiredCount - staffCount)
                            + "人不足");
                }

                if (leaderCount < requiredLeaderCount) {
                    warnings.add(date + " " + segmentStart + "～" + segmentEnd
                            + "：リーダーが"
                            + (requiredLeaderCount - leaderCount)
                            + "人不足");
                }
            }
        }

        return warnings;
    }
    public static void saveNote(LocalDate workDate, String note)
            throws SQLException {
        saveNote(workDate, note, false);
    }

    public static void saveNote(
            LocalDate workDate, String note, boolean useCustomShifts)
            throws SQLException {

        String savedNote = note == null ? "" : note.trim();

        if (savedNote.length() > 200) {
            throw new SQLException("メモは200文字以内にしてください。");
        }

        String updateSql = """
            UPDATE staffing_day_notes
            SET note = ?, use_custom_shifts = ?
            WHERE work_date = ?
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement update =
                     connection.prepareStatement(updateSql)) {

            update.setString(1, savedNote);
            update.setBoolean(2, useCustomShifts);
            update.setDate(3, java.sql.Date.valueOf(workDate));

            if (update.executeUpdate() == 0) {
                String insertSql = """
                    INSERT INTO staffing_day_notes
                        (work_date, note, use_custom_shifts)
                    VALUES (?, ?, ?)
                    """;

                try (PreparedStatement insert =
                             connection.prepareStatement(insertSql)) {
                    insert.setDate(1, java.sql.Date.valueOf(workDate));
                    insert.setString(2, savedNote);
                    insert.setBoolean(3, useCustomShifts);
                    insert.executeUpdate();
                }
            }
        }
    }

    public static Map<LocalDate, String> findNotesForPeriod(
            LocalDate periodStart, LocalDate periodEnd) throws SQLException {

        String sql = """
            SELECT work_date, note
            FROM staffing_day_notes
            WHERE work_date BETWEEN ? AND ?
            ORDER BY work_date
            """;

        Map<LocalDate, String> notes = new HashMap<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, java.sql.Date.valueOf(periodStart));
            statement.setDate(2, java.sql.Date.valueOf(periodEnd));

            try (java.sql.ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    LocalDate date =
                            result.getDate("work_date").toLocalDate();
                    notes.put(date, result.getString("note"));
                }
            }
        }

        return notes;
    }
    public static Set<LocalDate> findCustomShiftDates(
            LocalDate periodStart, LocalDate periodEnd) throws SQLException {

        String sql = """
            SELECT work_date
            FROM staffing_day_notes
            WHERE work_date BETWEEN ? AND ?
              AND use_custom_shifts = TRUE
            """;

        Set<LocalDate> dates = new HashSet<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, java.sql.Date.valueOf(periodStart));
            statement.setDate(2, java.sql.Date.valueOf(periodEnd));

            try (java.sql.ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    dates.add(result.getDate("work_date").toLocalDate());
                }
            }
        }

        return dates;
    }
    public static void deleteInterval(long id) throws SQLException {
        String sql = """
            DELETE FROM staffing_coverage_requirements
            WHERE id = ?
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            if (statement.executeUpdate() == 0) {
                throw new SQLException("削除する時間帯が見つかりません。");
            }
        }
    }
}
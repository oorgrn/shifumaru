package com.shifumaru.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import com.shifumaru.model.ScheduleDraftEntry;
import com.shifumaru.model.ShiftAssignmentEntry;

public class ShiftScheduleDao {

    public static long createDraft(
            String periodStart,
            String periodEnd,
            long adminUserId) throws SQLException {

        LocalDate start = LocalDate.parse(periodStart);
        LocalDate end = LocalDate.parse(periodEnd);

        if (start.isAfter(end)) {
            throw new SQLException("終了日は開始日より後にしてください。");
        }

        String sql = """
            INSERT INTO shift_schedules (period_start, period_end, created_by)
            VALUES (?, ?, ?)
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, PreparedStatement.RETURN_GENERATED_KEYS)) {

            statement.setDate(1, java.sql.Date.valueOf(start));
            statement.setDate(2, java.sql.Date.valueOf(end));
            statement.setLong(3, adminUserId);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }

        throw new SQLException("シフト案を作成できませんでした。");
    }
    public static void saveAssignment(
            long scheduleId,
            long userId,
            LocalDate workDate,
            String shiftType,
            LocalTime startTime,
            LocalTime endTime,
            Long requestEntryId) throws SQLException {

        if (!startTime.isBefore(endTime)) {
            throw new SQLException("終了時刻は開始時刻より後にしてください。");
        }

        String checkSql = """
            SELECT id
            FROM shift_schedules
            WHERE id = ?
              AND status = 'DRAFT'
              AND ? BETWEEN period_start AND period_end
            """;

        String insertSql = """
            INSERT INTO shift_assignments (
                schedule_id, user_id, work_date, shift_type,
                start_time, end_time, source_request_entry_id
            )
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection connection = Database.getConnection()) {
            try (PreparedStatement check =
                         connection.prepareStatement(checkSql)) {
                check.setLong(1, scheduleId);
                check.setDate(2, java.sql.Date.valueOf(workDate));

                try (ResultSet result = check.executeQuery()) {
                    if (!result.next()) {
                        throw new SQLException(
                                "下書きが見つからないか、勤務日が対象期間外です。");
                    }
                }
            }

            try (PreparedStatement statement =
                         connection.prepareStatement(insertSql)) {
                statement.setLong(1, scheduleId);
                statement.setLong(2, userId);
                statement.setDate(3, java.sql.Date.valueOf(workDate));
                statement.setString(4, shiftType);
                statement.setTime(5, java.sql.Time.valueOf(startTime));
                statement.setTime(6, java.sql.Time.valueOf(endTime));

                if (requestEntryId == null) {
                    statement.setNull(7, java.sql.Types.BIGINT);
                } else {
                    statement.setLong(7, requestEntryId);
                }

                statement.executeUpdate();
            }
        }
    }
    public static void updateAssignment(
            long scheduleId,
            long userId,
            LocalDate workDate,
            String shiftType,
            LocalTime startTime,
            LocalTime endTime) throws SQLException {

        if (!startTime.isBefore(endTime)) {
            throw new SQLException("終了時刻は開始時刻より後にしてください。");
        }

        String sql = """
            UPDATE shift_assignments
            SET shift_type = ?, start_time = ?, end_time = ?
            WHERE schedule_id = ? AND user_id = ? AND work_date = ?
            AND EXISTS (
        		SELECT 1
        		FROM shift_schedules s
        		WHERE s.id = ? AND s.status = 'DRAFT'
        		)
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, shiftType);
            statement.setTime(2, java.sql.Time.valueOf(startTime));
            statement.setTime(3, java.sql.Time.valueOf(endTime));
            statement.setLong(4, scheduleId);
            statement.setLong(5, userId);
            statement.setDate(6, java.sql.Date.valueOf(workDate));
            statement.setLong(7, scheduleId);

            if (statement.executeUpdate() == 0) {
            		throw new SQLException("下書きの勤務が見つからないか、確定済みです。");     
            }
        }
    }
    public static void deleteAssignment(
            long scheduleId,
            long userId,
            LocalDate workDate) throws SQLException {

        String sql = """
            DELETE FROM shift_assignments
            WHERE schedule_id = ? AND user_id = ? AND work_date = ?
              AND EXISTS (
                  SELECT 1
                  FROM shift_schedules s
                  WHERE s.id = ? AND s.status = 'DRAFT'
              )
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, scheduleId);
            statement.setLong(2, userId);
            statement.setDate(3, java.sql.Date.valueOf(workDate));
            statement.setLong(4, scheduleId);

            if (statement.executeUpdate() == 0) {
                throw new SQLException("削除できる下書きの勤務が見つかりません。");
            }
        }
    }
    public static List<ScheduleDraftEntry> findDrafts()
            throws SQLException {

        String sql = """
            SELECT id, period_start, period_end
            FROM shift_schedules
            WHERE status = 'DRAFT'
            ORDER BY created_at DESC, id DESC
            """;

        List<ScheduleDraftEntry> drafts = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                drafts.add(new ScheduleDraftEntry(
                        result.getLong("id"),
                        result.getDate("period_start").toLocalDate(),
                        result.getDate("period_end").toLocalDate()));
            }
        }

        return drafts;
    }
    public static String findScheduleStatus(long scheduleId)
            throws SQLException {

        String sql = """
            SELECT status
            FROM shift_schedules
            WHERE id = ?
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, scheduleId);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getString("status");
                }
            }
        }

        throw new SQLException("シフト案が見つかりません。");
    }
    public static void deleteDraft(long scheduleId) throws SQLException {
        deleteScheduleByStatus(scheduleId, "DRAFT");
    }

    public static void deleteConfirmedSchedule(long scheduleId)
            throws SQLException {
        deleteScheduleByStatus(scheduleId, "CONFIRMED");
    }

    private static void deleteScheduleByStatus(
            long scheduleId, String requiredStatus) throws SQLException {

        String checkSql = """
            SELECT id
            FROM shift_schedules
            WHERE id = ? AND status = ?
            FOR UPDATE
            """;

        String deleteAssignmentsSql = """
            DELETE FROM shift_assignments
            WHERE schedule_id = ?
            """;

        String deleteScheduleSql = """
            DELETE FROM shift_schedules
            WHERE id = ? AND status = ?
            """;

        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);

            try {
                try (PreparedStatement check =
                             connection.prepareStatement(checkSql)) {
                    check.setLong(1, scheduleId);
                    check.setString(2, requiredStatus);

                    try (ResultSet result = check.executeQuery()) {
                        if (!result.next()) {
                            throw new SQLException("削除できるシフト案が見つかりません。");
                        }
                    }
                }

                try (PreparedStatement deleteAssignments =
                             connection.prepareStatement(deleteAssignmentsSql)) {
                    deleteAssignments.setLong(1, scheduleId);
                    deleteAssignments.executeUpdate();
                }

                try (PreparedStatement deleteSchedule =
                             connection.prepareStatement(deleteScheduleSql)) {
                    deleteSchedule.setLong(1, scheduleId);
                    deleteSchedule.setString(2, requiredStatus);

                    if (deleteSchedule.executeUpdate() == 0) {
                        throw new SQLException("シフト案を削除できませんでした。");
                    }
                }

                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }
    public static void confirmSchedule(long scheduleId) throws SQLException {
        String sql = """
            UPDATE shift_schedules
            SET status = 'CONFIRMED',
                confirmed_at = CURRENT_TIMESTAMP
            WHERE id = ? AND status = 'DRAFT'
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, scheduleId);

            if (statement.executeUpdate() == 0) {
                throw new SQLException("確定できる下書きが見つかりません。");
            }
        }
    }
    public static List<ShiftAssignmentEntry> findAssignmentData(
            long scheduleId) throws SQLException {

        String sql = """
            SELECT u.id, u.display_name, a.work_date, a.shift_type,
                   a.start_time, a.end_time
            FROM shift_assignments a
            JOIN users u ON a.user_id = u.id
            WHERE a.schedule_id = ?
            ORDER BY a.work_date, u.display_name
            """;

        List<ShiftAssignmentEntry> assignments = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, scheduleId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    assignments.add(new ShiftAssignmentEntry(
                            result.getLong("id"),
                            result.getString("display_name"),
                            result.getDate("work_date").toLocalDate(),
                            result.getString("shift_type"),
                            result.getTime("start_time").toLocalTime(),
                            result.getTime("end_time").toLocalTime()));
                }
            }
        }

        return assignments;
    }
    public static List<String> findAssignments(long scheduleId)
            throws SQLException {

        String sql = """
            SELECT u.display_name, a.work_date, a.shift_type,
                   a.start_time, a.end_time
            FROM shift_assignments a
            JOIN users u ON a.user_id = u.id
            WHERE a.schedule_id = ?
            ORDER BY a.work_date, u.display_name
            """;

        List<String> assignments = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, scheduleId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String type = switch (result.getString("shift_type")) {
                        case "FULL" -> "通し";
                        case "EARLY" -> "早番";
                        case "MIDDLE" -> "中番";
                        case "LATE" -> "遅番";
                        case "CUSTOM" -> "時間指定";
                        default -> "不明";
                    };

                    assignments.add(
                            result.getDate("work_date").toLocalDate()
                            + "　" + result.getString("display_name")
                            + "　" + type
                            + "　" + result.getTime("start_time")
                            + "～" + result.getTime("end_time"));
                }
            }
        }

        return assignments;
    }
    public static LocalDate[] findSchedulePeriod(long scheduleId)
            throws SQLException {

        String sql = """
            SELECT period_start, period_end
            FROM shift_schedules
            WHERE id = ?
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, scheduleId);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return new LocalDate[] {
                        result.getDate("period_start").toLocalDate(),
                        result.getDate("period_end").toLocalDate()
                    };
                }
            }
        }

        throw new SQLException("シフト案が見つかりません。");
    }
    public static long findLatestConfirmedScheduleId() throws SQLException {
        String sql = """
            SELECT id
            FROM shift_schedules
            WHERE status = 'CONFIRMED'
            ORDER BY confirmed_at DESC, id DESC
            FETCH FIRST 1 ROW ONLY
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            if (result.next()) {
                return result.getLong("id");
            }
        }

        throw new SQLException("確定済みシフトが見つかりません。");
    }
    public static LocalDate[] findLatestConfirmedPeriod()
            throws SQLException {

        String sql = """
            SELECT period_start, period_end
            FROM shift_schedules
            WHERE id = (
                SELECT MAX(id)
                FROM shift_schedules
                WHERE status = 'CONFIRMED'
            )
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            if (result.next()) {
                return new LocalDate[] {
                    result.getDate("period_start").toLocalDate(),
                    result.getDate("period_end").toLocalDate()
                };
            }
        }

        return null;
    }
    public static List<ShiftAssignmentEntry>
    findLatestConfirmedAssignmentData() throws SQLException {

String sql = """
    SELECT u.id, u.display_name, a.work_date, a.shift_type,
           a.start_time, a.end_time
    FROM shift_assignments a
    JOIN users u ON a.user_id = u.id
    JOIN shift_schedules s ON a.schedule_id = s.id
    WHERE s.id = (
        SELECT MAX(id)
        FROM shift_schedules
        WHERE status = 'CONFIRMED'
    )
    ORDER BY a.work_date, u.display_name
    """;

List<ShiftAssignmentEntry> assignments = new ArrayList<>();

try (Connection connection = Database.getConnection();
     PreparedStatement statement = connection.prepareStatement(sql);
     ResultSet result = statement.executeQuery()) {

    while (result.next()) {
        assignments.add(new ShiftAssignmentEntry(
                result.getLong("id"),
                result.getString("display_name"),
                result.getDate("work_date").toLocalDate(),
                result.getString("shift_type"),
                result.getTime("start_time").toLocalTime(),
                result.getTime("end_time").toLocalTime()));
    }
}

return assignments;
}
    public static List<String> findLatestConfirmedAssignments()
            throws SQLException {

        String sql = """
            SELECT a.work_date, u.display_name, a.shift_type,
                   a.start_time, a.end_time
            FROM shift_assignments a
            JOIN users u ON a.user_id = u.id
            JOIN shift_schedules s ON a.schedule_id = s.id
            WHERE s.id = (
                SELECT MAX(id)
                FROM shift_schedules
                WHERE status = 'CONFIRMED'
            )
            ORDER BY a.work_date, u.display_name
            """;

        List<String> assignments = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                String type = switch (result.getString("shift_type")) {
                    case "FULL" -> "通し";
                    case "EARLY" -> "早番";
                    case "MIDDLE" -> "中番";
                    case "LATE" -> "遅番";
                    case "CUSTOM" -> "時間指定";
                    default -> "不明";
                };

                assignments.add(
                        result.getDate("work_date").toLocalDate()
                        + "　" + result.getString("display_name")
                        + "　" + type
                        + "　" + result.getTime("start_time")
                        + "～" + result.getTime("end_time"));
            }
        }

        return assignments;
    }
}
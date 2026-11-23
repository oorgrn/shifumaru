package com.shifumaru.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.shifumaru.model.ShiftRequestEntry;

public class ShiftRequestDao {

    public static long findOrCreateRequest(long userId, LocalDate workDate)
            throws SQLException {

        String periodSql = """
            SELECT period_start, period_end, deadline_at
            FROM request_periods
            WHERE period_start <= ?
              AND period_end >= ?
              AND deadline_at > CURRENT_TIMESTAMP
            ORDER BY deadline_at
            FETCH FIRST 1 ROW ONLY
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement periodStatement =
                     connection.prepareStatement(periodSql)) {

            periodStatement.setDate(1, java.sql.Date.valueOf(workDate));
            periodStatement.setDate(2, java.sql.Date.valueOf(workDate));

            try (ResultSet period = periodStatement.executeQuery()) {
                if (!period.next()) {
                    throw new SQLException("この日付の受付期間がありません。");
                }

                String findSql = """
                    SELECT id FROM shift_requests
                    WHERE user_id = ? AND period_start = ? AND period_end = ?
                    """;

                try (PreparedStatement findStatement =
                             connection.prepareStatement(findSql)) {
                    findStatement.setLong(1, userId);
                    findStatement.setDate(2, period.getDate("period_start"));
                    findStatement.setDate(3, period.getDate("period_end"));

                    try (ResultSet existing = findStatement.executeQuery()) {
                        if (existing.next()) {
                            return existing.getLong("id");
                        }
                    }
                }

                String insertSql = """
                    INSERT INTO shift_requests
                        (user_id, period_start, period_end, deadline_at)
                    VALUES (?, ?, ?, ?)
                    """;

                try (PreparedStatement insertStatement =
                             connection.prepareStatement(
                                     insertSql,
                                     PreparedStatement.RETURN_GENERATED_KEYS)) {
                    insertStatement.setLong(1, userId);
                    insertStatement.setDate(2, period.getDate("period_start"));
                    insertStatement.setDate(3, period.getDate("period_end"));
                    insertStatement.setTimestamp(4, period.getTimestamp("deadline_at"));
                    insertStatement.executeUpdate();

                    try (ResultSet keys = insertStatement.getGeneratedKeys()) {
                        if (keys.next()) {
                            return keys.getLong(1);
                        }
                    }
                }
            }
        }

        throw new SQLException("希望申請を作成できませんでした。");
    }
    public static void saveEntry(
            long requestId,
            LocalDate workDate,
            String preference,
            String customStart,
            String customEnd) throws SQLException {

        Time startTime = null;
        Time endTime = null;

        if ("CUSTOM".equals(preference)) {
            if (customStart == null || customStart.isBlank()
                    || customEnd == null || customEnd.isBlank()) {
                throw new SQLException("時間指定の場合は開始時刻と終了時刻が必要です。");
            }

            startTime = Time.valueOf(LocalTime.parse(customStart));
            endTime = Time.valueOf(LocalTime.parse(customEnd));

            if (!startTime.before(endTime)) {
                throw new SQLException("終了時刻は開始時刻より後にしてください。");
            }
        }

        String updateSql = """
            UPDATE request_entries
            SET preference_type = ?, custom_start = ?, custom_end = ?
            WHERE request_id = ? AND work_date = ?
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement update = connection.prepareStatement(updateSql)) {
        	String oldPreference = null;
        	Time oldStart = null;
        	Time oldEnd = null;

        	String oldSql = """
        	    SELECT preference_type, custom_start, custom_end
        	    FROM request_entries
        	    WHERE request_id = ? AND work_date = ?
        	    """;

        	try (PreparedStatement oldStatement = connection.prepareStatement(oldSql)) {
        	    oldStatement.setLong(1, requestId);
        	    oldStatement.setDate(2, java.sql.Date.valueOf(workDate));

        	    try (ResultSet oldResult = oldStatement.executeQuery()) {
        	        if (oldResult.next()) {
        	            oldPreference = oldResult.getString("preference_type");
        	            oldStart = oldResult.getTime("custom_start");
        	            oldEnd = oldResult.getTime("custom_end");
        	        }
        	    }
        	}

        	if (oldPreference != null
        	        && (!oldPreference.equals(preference)
        	        || !Objects.equals(oldStart, startTime)
        	        || !Objects.equals(oldEnd, endTime))) {
        	    insertHistory(
        	            connection, requestId, workDate,
        	            oldPreference, oldStart, oldEnd,
        	            preference, startTime, endTime);
        	}

            update.setString(1, preference);
            update.setTime(2, startTime);
            update.setTime(3, endTime);
            update.setLong(4, requestId);
            update.setDate(5, java.sql.Date.valueOf(workDate));

            if (update.executeUpdate() == 0) {
                String insertSql = """
                    INSERT INTO request_entries
                        (request_id, work_date, preference_type, custom_start, custom_end)
                    VALUES (?, ?, ?, ?, ?)
                    """;

                try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                    insert.setLong(1, requestId);
                    insert.setDate(2, java.sql.Date.valueOf(workDate));
                    insert.setString(3, preference);
                    insert.setTime(4, startTime);
                    insert.setTime(5, endTime);
                    insert.executeUpdate();
                }
            }
            String submittedSql = """
            	    UPDATE shift_requests
            	    SET submitted_at = CURRENT_TIMESTAMP
            	    WHERE id = ?
            	    """;

            	try (PreparedStatement submitted =
            	             connection.prepareStatement(submittedSql)) {
            	    submitted.setLong(1, requestId);
            	    submitted.executeUpdate();
            	}
        }
    }
    public static Map<LocalDate, ShiftRequestEntry> findEntriesForUserPeriod(
            long userId, LocalDate periodStart, LocalDate periodEnd)
            throws SQLException {

        String sql = """
            SELECT e.id, r.user_id, u.leader_flag,
                   e.work_date, e.preference_type,
                   e.custom_start, e.custom_end
            FROM request_entries e
            JOIN shift_requests r ON e.request_id = r.id
            JOIN users u ON r.user_id = u.id
            WHERE r.user_id = ?
              AND r.period_start = ?
              AND r.period_end = ?
            ORDER BY e.work_date
            """;

        Map<LocalDate, ShiftRequestEntry> entries = new HashMap<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, userId);
            statement.setDate(2, java.sql.Date.valueOf(periodStart));
            statement.setDate(3, java.sql.Date.valueOf(periodEnd));

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    LocalDate workDate =
                            result.getDate("work_date").toLocalDate();
                    java.sql.Time start = result.getTime("custom_start");
                    java.sql.Time end = result.getTime("custom_end");

                    entries.put(workDate, new ShiftRequestEntry(
                            result.getLong("id"),
                            result.getLong("user_id"),
                            result.getBoolean("leader_flag"),
                            workDate,
                            result.getString("preference_type"),
                            start == null ? null : start.toLocalTime(),
                            end == null ? null : end.toLocalTime()));
                }
            }
        }

        return entries;
    }
    public static List<String> findEntriesForUser(long userId)
            throws SQLException {

        String sql = """
            SELECT e.work_date, e.preference_type, e.custom_start, e.custom_end
            FROM request_entries e
            JOIN shift_requests r ON e.request_id = r.id
            WHERE r.user_id = ?
            ORDER BY e.work_date
            """;

        List<String> entries = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, userId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                	String type = result.getString("preference_type");
                	String line = result.getDate("work_date").toLocalDate()
                	        + "：" + preferenceLabel(type);

                	if ("CUSTOM".equals(type)) {
                        line += " " + result.getTime("custom_start")
                                + "～" + result.getTime("custom_end");
                    }

                    entries.add(line);
                }
            }
        }

        return entries;
    }
    public static List<String> findAllEntries() throws SQLException {

    	String sql = """
    		    SELECT u.display_name, e.work_date, e.preference_type,
    		           e.custom_start, e.custom_end,
    		           r.period_start, r.period_end
    		    FROM request_entries e
    		    JOIN shift_requests r ON e.request_id = r.id
    		    JOIN users u ON r.user_id = u.id
    		    JOIN (
    		        SELECT period_start, period_end
    		        FROM request_periods
    		        ORDER BY created_at DESC, id DESC
    		        FETCH FIRST 1 ROW ONLY
    		    ) latest
    		      ON r.period_start = latest.period_start
    		     AND r.period_end = latest.period_end
    		    ORDER BY e.work_date, u.display_name
    		    """;

        List<String> entries = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
            	String type = result.getString("preference_type");
            	String line = "【受付期間 "
            	        + result.getDate("period_start").toLocalDate()
            	        + "～"
            	        + result.getDate("period_end").toLocalDate()
            	        + "】 "
            	        + result.getDate("work_date").toLocalDate()
            	        + "　" + result.getString("display_name")
            	        + "　" + preferenceLabel(type);

            	if ("CUSTOM".equals(type)) {
                    line += " " + result.getTime("custom_start")
                            + "～" + result.getTime("custom_end");
                }

                entries.add(line);
            }
        }

        return entries;
    }
    public static List<String> findEntriesForPeriod(
            LocalDate periodStart,
            LocalDate periodEnd) throws SQLException {

        String sql = """
            SELECT u.display_name, e.work_date, e.preference_type,
                   e.custom_start, e.custom_end
            FROM request_entries e
            JOIN shift_requests r ON e.request_id = r.id
            JOIN users u ON r.user_id = u.id
            WHERE e.work_date BETWEEN ? AND ?
            ORDER BY e.work_date, u.display_name
            """;

        List<String> entries = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, java.sql.Date.valueOf(periodStart));
            statement.setDate(2, java.sql.Date.valueOf(periodEnd));

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String type = result.getString("preference_type");

                    String line = result.getDate("work_date").toLocalDate()
                            + "　" + result.getString("display_name")
                            + "　" + preferenceLabel(type);

                    if ("CUSTOM".equals(type)) {
                        line += " " + result.getTime("custom_start")
                                + "～" + result.getTime("custom_end");
                    }

                    entries.add(line);
                }
            }
        }

        return entries;
    }
   
    public static List<ShiftRequestEntry> findRequestDataForPeriod(
            LocalDate periodStart,
            LocalDate periodEnd) throws SQLException {

    	String sql = """
    		    WITH ranked_requests AS (
    		        SELECT e.id, r.user_id, u.leader_flag, u.display_name,
    		               e.work_date, e.preference_type,
    		               e.custom_start, e.custom_end,
    		               ROW_NUMBER() OVER (
    		                   PARTITION BY r.user_id, e.work_date
    		                   ORDER BY COALESCE(
    		                       r.submitted_at,
    		                       TIMESTAMP '1970-01-01 00:00:00'
    		                   ) DESC, e.id DESC
    		               ) AS row_num
    		        FROM request_entries e
    		        JOIN shift_requests r ON e.request_id = r.id
    		        JOIN users u ON r.user_id = u.id
    		        WHERE e.work_date BETWEEN ? AND ?
    		    )
    		    SELECT id, user_id, leader_flag, work_date, preference_type,
    		           custom_start, custom_end
    		    FROM ranked_requests
    		    WHERE row_num = 1
    		    ORDER BY work_date, leader_flag DESC, display_name
    		    """;

        List<ShiftRequestEntry> requests = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, java.sql.Date.valueOf(periodStart));
            statement.setDate(2, java.sql.Date.valueOf(periodEnd));
           
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Time start = result.getTime("custom_start");
                    Time end = result.getTime("custom_end");

                    requests.add(new ShiftRequestEntry(
                            result.getLong("id"),
                            result.getLong("user_id"),
                            result.getBoolean("leader_flag"),
                            result.getDate("work_date").toLocalDate(),
                            result.getString("preference_type"),
                            start == null ? null : start.toLocalTime(),
                            end == null ? null : end.toLocalTime()));
                }
            }
        }

        return requests;
    }
        
    private static String preferenceLabel(String type) {
        return switch (type) {
            case "OFF" -> "休み";
            case "FULL" -> "終日OK";
            case "EARLY" -> "早番";
            case "MIDDLE" -> "中番";
            case "LATE" -> "遅番";
            case "CUSTOM" -> "時間指定";
            default -> "不明";
        };
    }
    private static void insertHistory(
            Connection connection,
            long requestId,
            LocalDate workDate,
            String oldPreference,
            Time oldStart,
            Time oldEnd,
            String newPreference,
            Time newStart,
            Time newEnd) throws SQLException {

        String sql = """
            INSERT INTO request_entry_history (
                request_id, work_date,
                old_preference_type, old_custom_start, old_custom_end,
                new_preference_type, new_custom_start, new_custom_end
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, requestId);
            statement.setDate(2, java.sql.Date.valueOf(workDate));
            statement.setString(3, oldPreference);
            statement.setTime(4, oldStart);
            statement.setTime(5, oldEnd);
            statement.setString(6, newPreference);
            statement.setTime(7, newStart);
            statement.setTime(8, newEnd);
            statement.executeUpdate();
        }
    }
    public static List<String> findAllHistory() throws SQLException {

        String sql = """
            SELECT h.changed_at, h.work_date,
                   h.old_preference_type, h.old_custom_start, h.old_custom_end,
                   h.new_preference_type, h.new_custom_start, h.new_custom_end,
                   u.display_name
            FROM request_entry_history h
            JOIN shift_requests r ON h.request_id = r.id
            JOIN users u ON r.user_id = u.id
            ORDER BY h.changed_at DESC
            """;

        List<String> historyList = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                String oldValue = preferenceLabel(
                        result.getString("old_preference_type"));
                String newValue = preferenceLabel(
                        result.getString("new_preference_type"));

                if ("CUSTOM".equals(result.getString("old_preference_type"))) {
                    oldValue += " " + result.getTime("old_custom_start")
                            + "～" + result.getTime("old_custom_end");
                }

                if ("CUSTOM".equals(result.getString("new_preference_type"))) {
                    newValue += " " + result.getTime("new_custom_start")
                            + "～" + result.getTime("new_custom_end");
                }

                historyList.add(
                        result.getTimestamp("changed_at").toLocalDateTime()
                        + "　" + result.getDate("work_date").toLocalDate()
                        + "　" + result.getString("display_name")
                        + "：「" + oldValue + "」→「" + newValue + "」");
            }
        }

        return historyList;
    }
}
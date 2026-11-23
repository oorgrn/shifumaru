package com.shifumaru.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class ShiftTemplateDao {

    public static void save(
            String templateType, String startTime, String endTime)
            throws SQLException {

        LocalTime start = LocalTime.parse(startTime);
        LocalTime end = LocalTime.parse(endTime);

        if (!start.isBefore(end)) {
            throw new SQLException("終了時刻は開始時刻より後にしてください。");
        }

        String updateSql = """
            UPDATE shift_templates
            SET start_time = ?, end_time = ?, active = TRUE
            WHERE template_type = ?
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement update = connection.prepareStatement(updateSql)) {

            update.setTime(1, Time.valueOf(start));
            update.setTime(2, Time.valueOf(end));
            update.setString(3, templateType);

            if (update.executeUpdate() == 0) {
                String insertSql = """
                    INSERT INTO shift_templates
                        (template_type, start_time, end_time)
                    VALUES (?, ?, ?)
                    """;

                try (PreparedStatement insert =
                             connection.prepareStatement(insertSql)) {
                    insert.setString(1, templateType);
                    insert.setTime(2, Time.valueOf(start));
                    insert.setTime(3, Time.valueOf(end));
                    insert.executeUpdate();
                }
            }
        }
    }
    public static List<String> findAll() throws SQLException {

        String sql = """
            SELECT template_type, start_time, end_time
            FROM shift_templates
            WHERE active = TRUE
            ORDER BY template_type
            """;

        List<String> templates = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
            	String type = result.getString("template_type");

            	String typeLabel = switch (type) {
            	    case "FULL" -> "通し";
            	    case "EARLY" -> "早番";
            	    case "MIDDLE" -> "中番";
            	    case "LATE" -> "遅番";
            	    default -> "不明";
            	};

                templates.add(
                		typeLabel + "："+ result.getTime("start_time")
                        + "～" + result.getTime("end_time"));
            }
        }

        return templates;
    }
    public static LocalTime[] findTimes(String templateType)
            throws SQLException {

        String sql = """
            SELECT start_time, end_time
            FROM shift_templates
            WHERE template_type = ? AND active = TRUE
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, templateType);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return new LocalTime[] {
                        result.getTime("start_time").toLocalTime(),
                        result.getTime("end_time").toLocalTime()
                    };
                }
            }
        }

        return null;
    }
}

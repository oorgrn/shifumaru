package com.shifumaru.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class RequestPeriodDao {

    public static void save(String periodStart, String periodEnd, String deadlineAt)
            throws SQLException {

        String sql = """
            INSERT INTO request_periods (period_start, period_end, deadline_at)
            VALUES (?, ?, ?)
            """;

        LocalDate start = LocalDate.parse(periodStart);
        LocalDate end = LocalDate.parse(periodEnd);
        LocalDateTime deadline = LocalDateTime.parse(deadlineAt);

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, java.sql.Date.valueOf(start));
            statement.setDate(2, java.sql.Date.valueOf(end));
            statement.setTimestamp(3, Timestamp.valueOf(deadline));

            statement.executeUpdate();
        }
    }
    public static boolean isAcceptingRequests(LocalDate workDate)
            throws SQLException {

        String sql = """
            SELECT COUNT(*)
            FROM request_periods
            WHERE period_start <= ?
              AND period_end >= ?
              AND deadline_at > CURRENT_TIMESTAMP
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, java.sql.Date.valueOf(workDate));
            statement.setDate(2, java.sql.Date.valueOf(workDate));

            try (var result = statement.executeQuery()) {
                result.next();
                return result.getInt(1) > 0;
            }
        }
    }
    public static String findOpenPeriodInfo() throws SQLException {

        String sql = """
            SELECT period_start, period_end, deadline_at
            FROM request_periods
            WHERE deadline_at > CURRENT_TIMESTAMP
              AND period_end >= CURRENT_DATE
            ORDER BY created_at DESC, id DESC
            FETCH FIRST 1 ROW ONLY
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            if (result.next()) {
                String start = result.getDate("period_start").toLocalDate().toString();
                String end = result.getDate("period_end").toLocalDate().toString();
                String deadline = result.getTimestamp("deadline_at")
                        .toLocalDateTime().toString().replace('T', ' ');

                return "受付期間：" + start + " ～ " + end
                        + "（締切：" + deadline + "）";
            }
        }

        return "現在、受付中の期間はありません。";
    }
    public static String[] findOpenPeriodRange() throws SQLException {

        String sql = """
            SELECT period_start, period_end
            FROM request_periods
            WHERE deadline_at > CURRENT_TIMESTAMP
              AND period_end >= CURRENT_DATE
            ORDER BY created_at DESC, id DESC
            FETCH FIRST 1 ROW ONLY
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            if (result.next()) {
                String start = result.getDate("period_start").toLocalDate().toString();
                String end = result.getDate("period_end").toLocalDate().toString();

                return new String[] { start, end };
            }
        }

        return null;
    }
    public static String[] findLatestPeriodRange() throws SQLException {

        String sql = """
            SELECT period_start, period_end
            FROM request_periods
            ORDER BY created_at DESC, id DESC
            FETCH FIRST 1 ROW ONLY
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            if (result.next()) {
                String start =
                        result.getDate("period_start").toLocalDate().toString();
                String end =
                        result.getDate("period_end").toLocalDate().toString();

                return new String[] { start, end };
            }
        }

        return null;
    }
}
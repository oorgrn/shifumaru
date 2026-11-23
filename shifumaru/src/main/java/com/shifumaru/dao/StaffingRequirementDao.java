package com.shifumaru.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.shifumaru.model.StaffingRequirementEntry;

public class StaffingRequirementDao {

    public static void save(
            String workDate,
            String templateType,
            int requiredCount,
            int leaderRequiredCount) throws SQLException {

        if (requiredCount < 0 || leaderRequiredCount < 0
                || leaderRequiredCount > requiredCount) {
            throw new SQLException("人数の設定を確認してください。");
        }

        LocalDate date = LocalDate.parse(workDate);

        String updateSql = """
            UPDATE staffing_requirements
            SET required_count = ?, leader_required_count = ?
            WHERE work_date = ? AND template_type = ?
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement update = connection.prepareStatement(updateSql)) {

            update.setInt(1, requiredCount);
            update.setInt(2, leaderRequiredCount);
            update.setDate(3, java.sql.Date.valueOf(date));
            update.setString(4, templateType);

            if (update.executeUpdate() == 0) {
                String insertSql = """
                    INSERT INTO staffing_requirements
                        (work_date, template_type,
                         required_count, leader_required_count)
                    VALUES (?, ?, ?, ?)
                    """;

                try (PreparedStatement insert =
                             connection.prepareStatement(insertSql)) {
                    insert.setDate(1, java.sql.Date.valueOf(date));
                    insert.setString(2, templateType);
                    insert.setInt(3, requiredCount);
                    insert.setInt(4, leaderRequiredCount);
                    insert.executeUpdate();
                }
            }
        }
    }
    public static List<String> findAll() throws SQLException {

        String sql = """
            SELECT work_date, template_type,
                   required_count, leader_required_count
            FROM staffing_requirements
            ORDER BY work_date, template_type
            """;

        List<String> requirements = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             java.sql.ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                String type = switch (result.getString("template_type")) {
                    case "FULL" -> "通し";
                    case "EARLY" -> "早番";
                    case "MIDDLE" -> "中番";
                    case "LATE" -> "遅番";
                    default -> "不明";
                };

                requirements.add(
                        result.getDate("work_date").toLocalDate()
                        + "　" + type
                        + "：スタッフ" + result.getInt("required_count") + "人"
                        + "／リーダー" + result.getInt("leader_required_count") + "人");
            }
        }

        return requirements;
    }
    public static Map<String, StaffingRequirementEntry> findForPeriod(
            LocalDate periodStart,
            LocalDate periodEnd) throws SQLException {

        String sql = """
            SELECT work_date, template_type,
                   required_count, leader_required_count
            FROM staffing_requirements
            WHERE work_date BETWEEN ? AND ?
            ORDER BY work_date, template_type
            """;

        Map<String, StaffingRequirementEntry> requirements = new HashMap<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, java.sql.Date.valueOf(periodStart));
            statement.setDate(2, java.sql.Date.valueOf(periodEnd));

            try (java.sql.ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    LocalDate workDate =
                            result.getDate("work_date").toLocalDate();
                    String type = result.getString("template_type");
                    String key = workDate + ":" + type;

                    requirements.put(key, new StaffingRequirementEntry(
                            workDate,
                            type,
                            result.getInt("required_count"),
                            result.getInt("leader_required_count")));
                }
            }
        }

        return requirements;
    }
    public static int findRequiredCount(
            LocalDate workDate,
            String templateType) throws SQLException {

        String sql = """
            SELECT required_count
            FROM staffing_requirements
            WHERE work_date = ? AND template_type = ?
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, java.sql.Date.valueOf(workDate));
            statement.setString(2, templateType);

            try (java.sql.ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getInt("required_count");
                }
            }
        }

        return 0;
    }
    public static List<String> findShortageWarnings(
            LocalDate periodStart,
            LocalDate periodEnd,
            Map<String, Integer> assignedCounts,
            Map<String, Integer> assignedLeaderCounts) throws SQLException {

        String sql = """
            SELECT work_date, template_type,
                   required_count, leader_required_count
            FROM staffing_requirements
            WHERE work_date BETWEEN ? AND ?
            ORDER BY work_date, template_type
            """;

        List<String> warnings = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, java.sql.Date.valueOf(periodStart));
            statement.setDate(2, java.sql.Date.valueOf(periodEnd));

            try (java.sql.ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    LocalDate workDate =
                            result.getDate("work_date").toLocalDate();
                    String type = result.getString("template_type");
                    String key = workDate + ":" + type;

                    int required = result.getInt("required_count");
                    int assigned = assignedCounts.getOrDefault(key, 0);
                    int requiredLeaders =
                            result.getInt("leader_required_count");
                    int assignedLeaders =
                            assignedLeaderCounts.getOrDefault(key, 0);

                    String label = switch (type) {
                        case "FULL" -> "通し";
                        case "EARLY" -> "早番";
                        case "MIDDLE" -> "中番";
                        case "LATE" -> "遅番";
                        default -> type;
                    };

                    if (assigned < required) {
                        warnings.add(
                                workDate + " " + label + "："
                                + (required - assigned) + "人不足");
                    }

                    if (assignedLeaders < requiredLeaders) {
                        warnings.add(
                                workDate + " " + label + "：リーダーが"
                                + (requiredLeaders - assignedLeaders)
                                + "人不足");
                    }
                }
            }
        }

        return warnings;
    }
    public static Map<String, Integer> findRequiredCounts(
            LocalDate periodStart,
            LocalDate periodEnd) throws SQLException {

        String sql = """
            SELECT work_date, template_type, required_count
            FROM staffing_requirements
            WHERE work_date BETWEEN ? AND ?
            """;

        Map<String, Integer> counts = new HashMap<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, java.sql.Date.valueOf(periodStart));
            statement.setDate(2, java.sql.Date.valueOf(periodEnd));

            try (java.sql.ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    LocalDate workDate =
                            result.getDate("work_date").toLocalDate();
                    String type = result.getString("template_type");
                    String key = workDate + ":" + type;

                    counts.put(key, result.getInt("required_count"));
                }
            }
        }

        return counts;
    }
}

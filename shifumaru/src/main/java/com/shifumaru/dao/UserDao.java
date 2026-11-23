package com.shifumaru.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.shifumaru.model.StaffEntry;
import com.shifumaru.security.PasswordUtil;

public class UserDao {

    public static void createDemoUsers() throws SQLException {
        createIfMissing(
                "shift-demo", "demo1234", "練習用スタッフ", "STAFF");
        createIfMissing(
                "admin-demo", "admin1234", "練習用管理者", "ADMIN");
    }

    private static void createIfMissing(
            String loginId, String password, String displayName, String role)
            throws SQLException {

        try (Connection connection = Database.getConnection()) {
            String checkSql = "SELECT id FROM users WHERE login_id = ?";

            try (PreparedStatement check =
                         connection.prepareStatement(checkSql)) {
                check.setString(1, loginId);

                try (ResultSet result = check.executeQuery()) {
                    if (result.next()) {
                        return;
                    }
                }
            }

            String insertSql = """
                INSERT INTO users (login_id, password_hash, display_name, role)
                VALUES (?, ?, ?, ?)
                """;

            try (PreparedStatement insert =
                         connection.prepareStatement(insertSql)) {
                insert.setString(1, loginId);
                insert.setString(2, PasswordUtil.hashPassword(password));
                insert.setString(3, displayName);
                insert.setString(4, role);
                insert.executeUpdate();
            }
        }
    }
    public static String authenticate(String loginId, String password)
            throws SQLException {

        String sql = """
            SELECT password_hash, role, active
            FROM users
            WHERE login_id = ?
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, loginId);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !result.getBoolean("active")) {
                    return null;
                }

                String savedHash = result.getString("password_hash");

                if (PasswordUtil.verifyPassword(password, savedHash)) {
                    return result.getString("role");
                }

                return null;
            }
        }
    }
    public static long findActiveStaffUserId(String loginId)
            throws SQLException {

        String sql = """
            SELECT id
            FROM users
            WHERE login_id = ?
              AND role = 'STAFF'
              AND active = TRUE
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, loginId);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getLong("id");
                }
            }
        }

        throw new SQLException("有効なスタッフが見つかりません。");
    }
    public static long findActiveUserId(String loginId) throws SQLException {
        String sql = """
            SELECT id
            FROM users
            WHERE login_id = ? AND active = TRUE
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, loginId);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getLong("id");
                }
            }
        }

        throw new SQLException("ログイン中のスタッフが見つかりません。");
    }
    public static void createStaff(
            String loginId, String password, String displayName)
            throws SQLException {

        String sql = """
            INSERT INTO users (login_id, password_hash, display_name, role)
            VALUES (?, ?, ?, 'STAFF')
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, loginId);
            statement.setString(2, PasswordUtil.hashPassword(password));
            statement.setString(3, displayName);

            statement.executeUpdate();
        }
    }
    public static List<StaffEntry> findAllStaff() throws SQLException {
        String sql = """
            SELECT login_id, display_name, leader_flag
            FROM users
            WHERE role = 'STAFF' AND active = TRUE
            ORDER BY CASE WHEN leader_flag = TRUE THEN 0 ELSE 1 END, id ASC
            """;

        List<StaffEntry> staffList = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                staffList.add(new StaffEntry(
                        result.getString("login_id"),
                        result.getString("display_name"),
                        result.getBoolean("leader_flag")));
            }
        }

        return staffList;
    }

    public static void deactivateStaff(String loginId) throws SQLException {
        String sql = """
            UPDATE users
            SET active = FALSE
            WHERE login_id = ? AND role = 'STAFF' AND active = TRUE
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, loginId);

            if (statement.executeUpdate() == 0) {
                throw new SQLException("対象のスタッフが見つかりません。");
            }
        }
    }
    public static void setLeaderFlag(String loginId, boolean leader)
            throws SQLException {

        String sql = """
            UPDATE users
            SET leader_flag = ?
            WHERE login_id = ? AND role = 'STAFF'
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBoolean(1, leader);
            statement.setString(2, loginId);

            if (statement.executeUpdate() == 0) {
                throw new SQLException("対象のスタッフが見つかりません。");
            }
        }
    }
}
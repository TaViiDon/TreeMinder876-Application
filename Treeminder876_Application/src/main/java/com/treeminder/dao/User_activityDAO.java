package com.treeminder.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import com.treeminder.model.User_activity;

public class User_activityDAO {

	// Insert a login event
    public static void logLogin(int userId) throws SQLException {
        String sql = "INSERT INTO user_activity (user_id, last_login, status, action) VALUES (?, NOW(), 'active', 'login')";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            int rowsAffected = ps.executeUpdate();
            System.out.println("Login logged for user ID " + userId + ". Rows affected: " + rowsAffected);
        } catch (SQLException e) {
            System.err.println("Error logging login for user ID " + userId);
            throw e;
        }
    }

    // Update logout time + calculate time spent
    public static void logLogout(int userId) throws SQLException {
        // Get the most recent login activity for this user
        String getLoginSql = "SELECT activity_id, last_login FROM user_activity WHERE user_id = ? AND action = 'login' AND status = 'active' ORDER BY last_login DESC LIMIT 1";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(getLoginSql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int activityId = rs.getInt("activity_id");
                    Timestamp lastLogin = rs.getTimestamp("last_login");
                    if (lastLogin != null) {
                        long timeSpentSeconds = (System.currentTimeMillis() - lastLogin.getTime()) / 1000;
                        
                        // Ensure time spent is not negative
                        if (timeSpentSeconds < 0) {
                            timeSpentSeconds = 0;
                        }
                        
                        // Update the login record with time spent and mark as completed
                        String updateSql = "UPDATE user_activity SET total_time_spent_seconds = ?, status = 'inactive', action = 'session' WHERE activity_id = ?";
                        try (PreparedStatement updateStmt = c.prepareStatement(updateSql)) {
                            updateStmt.setLong(1, timeSpentSeconds);
                            updateStmt.setInt(2, activityId);
                            updateStmt.executeUpdate();
                        }
                        
                        // Insert logout record
                        String logoutSql = "INSERT INTO user_activity (user_id, last_login, total_time_spent_seconds, status, action) " +
                                         "VALUES (?, NOW(), 0, 'inactive', 'logout')";
                        try (PreparedStatement logoutStmt = c.prepareStatement(logoutSql)) {
                            logoutStmt.setInt(1, userId);
                            logoutStmt.executeUpdate();
                        }
                        
                        System.out.println("Logout logged for user ID " + userId + ". Time spent: " + timeSpentSeconds + " seconds");
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Error logging logout for user ID " + userId);
            throw e;
        }
    }

    // New method: Update time spent for active sessions periodically
    public static void updateActiveSessionTime(int userId) throws SQLException {
        String sql = "UPDATE user_activity SET total_time_spent_seconds = " +
                    "GREATEST(0, TIMESTAMPDIFF(SECOND, last_login, NOW())) " +
                    "WHERE user_id = ? AND action = 'login' AND status = 'active'";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            int updated = ps.executeUpdate();
            if (updated > 0) {
                System.out.println("Updated active session time for user: " + userId);
            }
        }
    }

    // Updated method: Calculate time spent for all sessions that don't have it
    public static void calculateMissingTimeSpent() throws SQLException {
        // First, fix any negative time values
        String fixNegativeSql = "UPDATE user_activity SET total_time_spent_seconds = 0 " +
                               "WHERE total_time_spent_seconds < 0";
        
        // Update active sessions with current time
        String activeSessionsSql = "UPDATE user_activity " +
                                  "SET total_time_spent_seconds = GREATEST(0, TIMESTAMPDIFF(SECOND, last_login, NOW())) " +
                                  "WHERE action = 'login' AND status = 'active'";
        
        // For inactive login sessions without time, set a reasonable default or calculate from next logout
        String inactiveSessionsSql = "UPDATE user_activity ua1\r\n"
        		+ "JOIN (\r\n"
        		+ "    SELECT \r\n"
        		+ "        ua2.user_id,\r\n"
        		+ "        ua2.last_login AS next_login,\r\n"
        		+ "        ua2_prev.last_login AS current_login,\r\n"
        		+ "        TIMESTAMPDIFF(\r\n"
        		+ "            SECOND,\r\n"
        		+ "            ua2_prev.last_login,\r\n"
        		+ "            COALESCE(ua2.last_login, NOW())\r\n"
        		+ "        ) AS diff_seconds\r\n"
        		+ "    FROM user_activity ua2_prev\r\n"
        		+ "    LEFT JOIN user_activity ua2 \r\n"
        		+ "        ON ua2.user_id = ua2_prev.user_id\r\n"
        		+ "        AND ua2.last_login > ua2_prev.last_login\r\n"
        		+ "        AND ua2.action IN ('logout', 'session')\r\n"
        		+ "    WHERE ua2_prev.action = 'login'\r\n"
        		+ "        AND ua2_prev.status = 'inactive'\r\n"
        		+ "        AND (ua2_prev.total_time_spent_seconds = 0 \r\n"
        		+ "             OR ua2_prev.total_time_spent_seconds IS NULL)\r\n"
        		+ ") AS calc\r\n"
        		+ "ON ua1.user_id = calc.user_id\r\n"
        		+ "AND ua1.last_login = calc.current_login\r\n"
        		+ "SET ua1.total_time_spent_seconds = GREATEST(0, calc.diff_seconds);\r\n";

        try (Connection c = DBConnection.getConnection()) {
            // Fix negative times
            try (PreparedStatement ps = c.prepareStatement(fixNegativeSql)) {
                int fixed = ps.executeUpdate();
                if (fixed > 0) {
                    System.out.println("Fixed " + fixed + " negative time values");
                }
            }
            
            // Update active sessions
            try (PreparedStatement ps = c.prepareStatement(activeSessionsSql)) {
                int updatedActive = ps.executeUpdate();
                if (updatedActive > 0) {
                    System.out.println("Updated " + updatedActive + " active sessions");
                }
            }
            
            // Update inactive sessions
            try (PreparedStatement ps = c.prepareStatement(inactiveSessionsSql)) {
                int updatedInactive = ps.executeUpdate();
                if (updatedInactive > 0) {
                    System.out.println("Updated " + updatedInactive + " inactive sessions");
                }
            }
            
            System.out.println("Completed time spent calculation");
        }
    }

    // List all logs (for admin view) - Updated to calculate real-time time spent
    public static List<User_activity> listAllLogs() throws SQLException {
        // First, update time spent for active sessions and fix any issues
        calculateMissingTimeSpent();
        
        List<User_activity> logs = new ArrayList<>();
        String sql = "SELECT ua.activity_id, ua.user_id, r.username, ua.last_login, " +
                     "ua.total_time_spent_seconds, ua.status, ua.action " +
                     "FROM user_activity ua " +
                     "JOIN register r ON ua.user_id = r.id " +
                     "ORDER BY ua.last_login DESC";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("Fetching user activity logs...");
            int count = 0;
            
            while (rs.next()) {
                User_activity log = new User_activity();
                log.setActivity_id(rs.getInt("activity_id"));
                log.setUser_id(rs.getInt("user_id"));
                log.setUsername(rs.getString("username"));
                log.setLoginTime(rs.getTimestamp("last_login") != null ? 
                    rs.getTimestamp("last_login").toLocalDateTime() : null);
                
                // Ensure time spent is not negative
                int timeSpent = rs.getInt("total_time_spent_seconds");
                if (timeSpent < 0) {
                    timeSpent = 0;
                }
                log.setTimeSpentSeconds(timeSpent);
                
                log.setAction(rs.getString("action"));
                logs.add(log);
                count++;
            }
            System.out.println("Retrieved " + count + " activity logs");
        } catch (SQLException e) {
            System.err.println("Error fetching activity logs");
            throw e;
        }
        return logs;
    }
    
    // Get activities for a specific user
    public static List<User_activity> getUserActivities(int userId) throws SQLException {
        // Update time spent first
        calculateMissingTimeSpent();
        
        List<User_activity> logs = new ArrayList<>();
        String sql = "SELECT * FROM user_activity WHERE user_id = ? ORDER BY last_login DESC";
        
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    User_activity log = new User_activity();
                    log.setActivity_id(rs.getInt("activity_id"));
                    log.setUser_id(rs.getInt("user_id"));
                    log.setLoginTime(rs.getTimestamp("last_login") != null ? 
                        rs.getTimestamp("last_login").toLocalDateTime() : null);
                    
                    // Ensure time spent is not negative
                    int timeSpent = rs.getInt("total_time_spent_seconds");
                    if (timeSpent < 0) {
                        timeSpent = 0;
                    }
                    log.setTimeSpentSeconds(timeSpent);
                    
                    log.setAction(rs.getString("action"));
                    logs.add(log);
                }
            }
        }
        return logs;
    }

    // Clean up old sessions and fix data issues
    public static void cleanupOldSessions() throws SQLException {
        // Mark very old active sessions as inactive
        String cleanupSql = "UPDATE user_activity SET status = 'inactive' " +
                           "WHERE action = 'login' AND status = 'active' " +
                           "AND last_login < DATE_SUB(NOW(), INTERVAL 24 HOUR)";
        
        // Fix any sessions with unrealistic time values (more than 30 days)
        String fixUnrealisticTimesSql = "UPDATE user_activity " +
                                       "SET total_time_spent_seconds = 86400 " + // 24 hours
                                       "WHERE total_time_spent_seconds > 2592000"; // 30 days in seconds
        
        try (Connection c = DBConnection.getConnection()) {
            // Cleanup old sessions
            try (PreparedStatement ps = c.prepareStatement(cleanupSql)) {
                int cleaned = ps.executeUpdate();
                if (cleaned > 0) {
                    System.out.println("Cleaned up " + cleaned + " old sessions");
                }
            }
            
            // Fix unrealistic times
            try (PreparedStatement ps = c.prepareStatement(fixUnrealisticTimesSql)) {
                int fixed = ps.executeUpdate();
                if (fixed > 0) {
                    System.out.println("Fixed " + fixed + " unrealistic time values");
                }
            }
        }
    }

    // Reset problematic data
    public static void resetProblematicData() throws SQLException {
        String resetSql = "UPDATE user_activity SET total_time_spent_seconds = 300 " + // 5 minutes default
                         "WHERE total_time_spent_seconds < 0 OR total_time_spent_seconds > 86400"; // negative or > 24 hours
        
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(resetSql)) {
            int reset = ps.executeUpdate();
            System.out.println("Reset " + reset + " problematic time records");
        }
    }
}

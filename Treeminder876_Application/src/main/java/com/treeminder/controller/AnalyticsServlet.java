package com.treeminder.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import org.json.JSONObject;

import com.treeminder.dao.DBConnection;

/**
 * Servlet implementation class AnalyticsServlet
 */
@WebServlet("/analytics")
public class AnalyticsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        
        try {
            JSONObject analyticsData = new JSONObject();
            
            // Get Access Levels distribution
            JSONObject accessLevels = getAccessLevels();
            analyticsData.put("accessLevels", accessLevels);
            
            // Get User Progress
            JSONObject userProgress = getUserProgress();
            analyticsData.put("userProgress", userProgress);
            
            // Get Removed Accounts
            JSONObject removedAccounts = getRemovedAccounts();
            analyticsData.put("removedAccounts", removedAccounts);
            
            resp.getWriter().print(analyticsData.toString());
            
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print("{\"error\": \"Failed to load analytics data\"}");
        }
    }
    
    private JSONObject getAccessLevels() throws Exception {
        JSONObject accessLevels = new JSONObject();
        String sql = "SELECT role, COUNT(*) as count FROM register WHERE status = 'active' GROUP BY role";
        
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                String role = rs.getString("role");
                int count = rs.getInt("count");
                accessLevels.put(role, count);
            }
        }
        return accessLevels;
    }
    
    private JSONObject getUserProgress() throws Exception {
        JSONObject userProgress = new JSONObject();
        
        // Get custodian progress
        JSONObject custodians = new JSONObject();
        String custodianSql = "SELECT " +
                "COUNT(DISTINCT ua.user_id) as login_count, " +
                "COALESCE(SUM(ua.total_time_spent_seconds), 0) as total_time, " +
                "MAX(ua.last_login) as last_access " +
                "FROM user_activity ua " +
                "JOIN register r ON ua.user_id = r.id " +
                "WHERE r.role = 'custodian' AND ua.action = 'login'";
        
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(custodianSql);
             ResultSet rs = ps.executeQuery()) {
            
            if (rs.next()) {
                custodians.put("timeLogin", rs.getInt("login_count"));
                custodians.put("timeSpent", rs.getInt("total_time"));
                custodians.put("lastAccessed", rs.getTimestamp("last_access") != null ? 
                    rs.getTimestamp("last_access").toString() : null);
            }
        }
        
        // Get admin/supplier progress
        JSONObject admins = new JSONObject();
        String adminSql = "SELECT " +
                "COUNT(DISTINCT ua.user_id) as login_count, " +
                "COALESCE(SUM(ua.total_time_spent_seconds), 0) as total_time, " +
                "MAX(ua.last_login) as last_access " +
                "FROM user_activity ua " +
                "JOIN register r ON ua.user_id = r.id " +
                "WHERE (r.role = 'admin' OR r.role = 'Admin supplier') AND ua.action = 'login'";
        
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(adminSql);
             ResultSet rs = ps.executeQuery()) {
            
            if (rs.next()) {
                admins.put("timeLogin", rs.getInt("login_count"));
                admins.put("timeSpent", rs.getInt("total_time"));
                admins.put("lastAccessed", rs.getTimestamp("last_access") != null ? 
                    rs.getTimestamp("last_access").toString() : null);
            }
        }
        
        userProgress.put("custodians", custodians);
        userProgress.put("admins", admins);
        
        return userProgress;
    }
    
    private JSONObject getRemovedAccounts() throws Exception {
        JSONObject removedAccounts = new JSONObject();
        
        // Total removed/deactivated accounts
        String totalSql = "SELECT COUNT(*) as count FROM register WHERE status = 'inactive'";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(totalSql);
             ResultSet rs = ps.executeQuery()) {
            
            if (rs.next()) {
                removedAccounts.put("total", rs.getInt("count"));
            }
        }
        
        // Removed this month
        String monthlySql = "SELECT COUNT(*) as count FROM register " +
                "WHERE status = 'inactive' AND MONTH(updated_at) = MONTH(CURRENT_DATE()) " +
                "AND YEAR(updated_at) = YEAR(CURRENT_DATE())";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(monthlySql);
             ResultSet rs = ps.executeQuery()) {
            
            if (rs.next()) {
                removedAccounts.put("thisMonth", rs.getInt("count"));
            }
        }
        
        // Currently deactivated accounts
        String deactivatedSql = "SELECT COUNT(*) as count FROM register WHERE status = 'inactive'";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(deactivatedSql);
             ResultSet rs = ps.executeQuery()) {
            
            if (rs.next()) {
                removedAccounts.put("deactivated", rs.getInt("count"));
            }
        }
        
        return removedAccounts;
    }
}

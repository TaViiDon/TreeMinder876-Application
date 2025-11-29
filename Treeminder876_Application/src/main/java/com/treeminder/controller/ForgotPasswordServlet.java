package com.treeminder.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.treeminder.dao.RegisterDAO;

/**
 * Servlet implementation class ForgotPasswordServlet
 */
@WebServlet("/forgot-password")
public class ForgotPasswordServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        String action = request.getParameter("action");
        String email = request.getParameter("email");
        String newPassword = request.getParameter("newPassword");
        
        System.out.println("=== FORGOT PASSWORD SERVLET CALLED ===");
        System.out.println("Action: " + action);
        System.out.println("Email: " + email);
        System.out.println("New Password provided: " + (newPassword != null && !newPassword.isEmpty() ? "YES" : "NO"));
        
        ObjectMapper mapper = new ObjectMapper();
        Map<String, Object> result = new HashMap<>();
        
        try {
            if ("resetPassword".equals(action)) {
                handleResetPassword(email, newPassword, result);
            } else {
                result.put("success", false);
                result.put("message", "Invalid action");
                System.out.println("Invalid action: " + action);
            }
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "Server error occurred: " + e.getMessage());
            System.out.println("Server error: " + e.getMessage());
        }
        
        System.out.println("Sending response: " + result);
        mapper.writeValue(response.getWriter(), result);
    }
    
    private void handleResetPassword(String email, String newPassword, Map<String, Object> result) {
        try {
            if (email == null || email.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "Email is required");
                System.out.println("Email validation failed");
                return;
            }
            
            if (newPassword == null || newPassword.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "New password is required");
                System.out.println("Password validation failed");
                return;
            }
            
            if (newPassword.length() < 6) {
                result.put("success", false);
                result.put("message", "Password must be at least 6 characters long");
                System.out.println("Password length validation failed");
                return;
            }
            
            // Check if email exists in database
            System.out.println("Checking if email exists: " + email);
            boolean emailExists = RegisterDAO.emailExists(email);
            System.out.println("Email exists: " + emailExists);
            
            if (!emailExists) {
                result.put("success", false);
                result.put("message", "No account found with this email address");
                System.out.println("Email not found in database");
                return;
            }
            
            // Update password in database
            System.out.println("Attempting to update password for email: " + email);
            boolean passwordUpdated = RegisterDAO.updatePassword(email, newPassword);
            System.out.println("Password update result: " + passwordUpdated);
            
            if (passwordUpdated) {
                result.put("success", true);
                result.put("message", "Password reset successfully");
                System.out.println("Password reset successful for email: " + email);
            } else {
                result.put("success", false);
                result.put("message", "Failed to reset password - database update failed");
                System.out.println("Password reset failed for email: " + email);
            }
            
        } catch (SQLException e) {
            System.err.println("SQL Exception in handleResetPassword: " + e.getMessage());
            result.put("success", false);
            result.put("message", "Database error: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("General Exception in handleResetPassword: " + e.getMessage());
            result.put("success", false);
            result.put("message", "Unexpected error: " + e.getMessage());
        }
    }
}
package com.treeminder.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;

import com.treeminder.dao.User_activityDAO;
import com.treeminder.model.Register;

/**
 * Servlet implementation class LogoutServlet
 */
@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        HttpSession session = request.getSession(false);
        
        if (session != null) {
            // Try to get userId from session attribute first (new way)
            Integer userId = (Integer) session.getAttribute("userId");
            String username = (String) session.getAttribute("username");
            
            // If userId is not found, try the old way with Register object
            if (userId == null) {
                Register reg = (Register) session.getAttribute("register");
                if (reg != null) {
                    userId = reg.getId();
                    username = reg.getUsername();
                }
            }
            
            // Log logout activity before invalidating session
            if (userId != null) {
                try {
                    User_activityDAO.logLogout(userId);
                    System.out.println("Logged logout for user: " + username);
                } catch (SQLException e) {
                    System.err.println("Failed to log logout activity for user " + username + ": " + e.getMessage());
                    // Continue with logout even if logging fails
                }
            }
            
            session.invalidate();
        }
        
        // Use context path for proper redirect
        String contextPath = request.getContextPath();
        response.sendRedirect(contextPath + "/LoginPage.html?logout=1");
    }
}
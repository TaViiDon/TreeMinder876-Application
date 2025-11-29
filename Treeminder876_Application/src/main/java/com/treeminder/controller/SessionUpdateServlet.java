package com.treeminder.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;

import com.treeminder.dao.User_activityDAO;

/**
 * Servlet implementation class SessionUpdateServlet
 */
@WebServlet("/session/update")
public class SessionUpdateServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        HttpSession session = request.getSession(false);
        
        if (session != null) {
            Integer userId = (Integer) session.getAttribute("userId");
            if (userId != null) {
                try {
                    // Update time spent for active session
                    User_activityDAO.updateActiveSessionTime(userId);
                    System.out.println("Updated session time for user: " + userId);
                    
                    response.setContentType("application/json");
                    response.getWriter().print("{\"status\": \"updated\"}");
                    
                } catch (SQLException e) {
                    System.err.println("Error updating session time for user " + userId + ": " + e.getMessage());
                    response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                    response.getWriter().print("{\"error\": \"Failed to update session\"}");
                }
            } else {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().print("{\"error\": \"No user ID in session\"}");
            }
        } else {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().print("{\"error\": \"No active session\"}");
        }
    }
}

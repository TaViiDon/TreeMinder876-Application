package com.treeminder.controller;



import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.treeminder.dao.MaintenanceDAO;
import com.treeminder.dao.PlantDAO;
import com.treeminder.model.MaintenanceTask;
import com.treeminder.model.Plant;
import com.treeminder.model.Register;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Servlet implementation class CustodianDashboardServlet
 */
@WebServlet("/custodian/dashboard")
public class CustodianDashboardServlet extends HttpServlet {
    
    private static final long serialVersionUID = 1L;
    private PlantDAO plantDAO;
    private MaintenanceDAO maintenanceDAO;
    private Gson gson;
    
    @Override
    public void init() throws ServletException {
        plantDAO = new PlantDAO();
        maintenanceDAO = new MaintenanceDAO();
        gson = new Gson();
    }
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        
        // Check for both possible session attribute names
        if (session == null || (session.getAttribute("user_id") == null && session.getAttribute("userId") == null)) {
            response.sendRedirect("../LoginPage.html");
            return;
        }
        
        // FIXED: Get user ID from either attribute
        int userId = session.getAttribute("user_id") != null ? 
                    (Integer) session.getAttribute("user_id") : 
                    (Integer) session.getAttribute("userId");
        
        String action = request.getParameter("action");
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        try {
            if ("getPlants".equals(action)) {
                List<Plant> plants = plantDAO.getPlantsByUserId(userId);
                String plantsJson = gson.toJson(plants);
                response.getWriter().write(plantsJson);
                
            } else if ("getMaintenanceTasks".equals(action)) {
                List<MaintenanceTask> tasks = maintenanceDAO.getMaintenanceTasksByUserId(userId);
                String tasksJson = gson.toJson(tasks);
                response.getWriter().write(tasksJson);
                
            } else if ("getCustodianDetails".equals(action)) {
                // FIXED: Allow admin suppliers to access custodian details
                Register user = (Register) session.getAttribute("register");
                String targetUserId = request.getParameter("userId");
                
                if (targetUserId != null) {
                    try {
                        int targetId = Integer.parseInt(targetUserId);
                        
                        // FIXED: Check if user is admin supplier OR if they're requesting their own details
                        if (user != null && ("admin supplier".equalsIgnoreCase(user.getRole()) || userId == targetId)) {
                            String custodianJson = getCustodianDetails(targetId);
                            response.getWriter().write(custodianJson);
                        } else {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.getWriter().write("{\"error\": \"Access denied\"}");
                        }
                    } catch (NumberFormatException e) {
                        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                        response.getWriter().write("{\"error\": \"Invalid user ID\"}");
                    }
                } else {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    response.getWriter().write("{\"error\": \"User ID required\"}");
                }
                
            } else {
                // Serve the dashboard page
                request.getRequestDispatcher("/CustodianDashboard.html").forward(request, response);
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"error\": \"Server error: " + e.getMessage() + "\"}");
        }
    }
    
    private String getCustodianDetails(int userId) {
        try (Connection conn = com.treeminder.dao.DBConnection.getConnection()) {
            String sql = "SELECT firstname, lastname, email, mobile, profile_picture " +
                        "FROM register WHERE id = ?";
            
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String firstname = rs.getString("firstname");
                        String lastname = rs.getString("lastname");
                        String email = rs.getString("email");
                        String mobile = rs.getString("mobile");
                        String profilePicture = rs.getString("profile_picture");
                        
                        // Create a proper Java object and convert to JSON using Gson
                        Map<String, String> custodianData = new HashMap<>();
                        custodianData.put("name", (firstname != null ? firstname : "") + " " + 
                                                (lastname != null ? lastname : ""));
                        custodianData.put("email", email != null ? email : "");
                        custodianData.put("mobile", mobile != null ? mobile : "");
                        custodianData.put("profile_picture", profilePicture != null ? profilePicture : "");
                        custodianData.put("contact", mobile != null ? mobile : 
                                         email != null ? email : "No contact info");
                        
                        // Use Gson to convert to JSON
                        return gson.toJson(custodianData);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // Return default using Gson
        Map<String, String> defaultData = new HashMap<>();
        defaultData.put("name", "Custodian #" + userId);
        defaultData.put("contact", "No contact info");
        defaultData.put("profile_picture", "");
        defaultData.put("email", "");
        defaultData.put("mobile", "");
        
        return gson.toJson(defaultData);
    }
}
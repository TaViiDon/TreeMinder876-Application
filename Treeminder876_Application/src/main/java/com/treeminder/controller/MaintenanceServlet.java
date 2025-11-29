package com.treeminder.controller;



import java.io.IOException;
import java.sql.Date;
import java.util.List;

import com.google.gson.Gson;
import com.treeminder.dao.MaintenanceDAO;
import com.treeminder.model.MaintenanceTask;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Servlet implementation class MaintenanceServlet
 */

@WebServlet("/custodian/maintenance")
@MultipartConfig(
	    maxFileSize = 1024 * 1024 * 10, // 10MB
	    maxRequestSize = 1024 * 1024 * 50 // 50MB
	)
public class MaintenanceServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    
    private MaintenanceDAO maintenanceDAO;
    private Gson gson;
    
    @Override
    public void init() throws ServletException {
        maintenanceDAO = new MaintenanceDAO();
        gson = new Gson();
    }
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        //System.out.println("GET request for maintenance tasks");
        System.out.println("POST request for maintenance tasks");

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            System.out.println("User not logged in for maintenance task retrieval");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("{\"success\": false, \"message\": \"Not logged in\"}");
            return;
        }
        
        int userId = (Integer) session.getAttribute("userId");
        
        try {
            List<MaintenanceTask> tasks = maintenanceDAO.getMaintenanceTasksByUserId(userId);
            String tasksJson = gson.toJson(tasks);
            response.getWriter().write(tasksJson);
            System.out.println("Retrieved " + tasks.size() + " maintenance tasks for user: " + userId);
            
        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"success\": false, \"message\": \"Error retrieving tasks: " + e.getMessage() + "\"}");
        }
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        System.out.println("POST request for maintenance task addition");
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            System.out.println("User not logged in for maintenance task addition");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("{\"success\": false, \"message\": \"Not logged in\"}");
            return;
        }
        
        int userId = (Integer) session.getAttribute("userId");
        System.out.println("User ID: " + userId);
        
        try {
            String plantIdStr = request.getParameter("plantId");
            String taskType = request.getParameter("taskType");
            String description = request.getParameter("description");
            String scheduledDateStr = request.getParameter("scheduledDate");
            
            System.out.println("Received parameters - plantId: " + plantIdStr + ", taskType: " + taskType + 
                             ", description: " + description + ", scheduledDate: " + scheduledDateStr);
            
            // Validate required parameters
            if (plantIdStr == null || plantIdStr.trim().isEmpty()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write("{\"success\": false, \"message\": \"Plant ID is required\"}");
                return;
            }
            
            if (taskType == null || taskType.trim().isEmpty()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write("{\"success\": false, \"message\": \"Task type is required\"}");
                return;
            }
            
            if (scheduledDateStr == null || scheduledDateStr.trim().isEmpty()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write("{\"success\": false, \"message\": \"Scheduled date is required\"}");
                return;
            }
            
            int plantId = Integer.parseInt(plantIdStr);
            Date scheduledDate = Date.valueOf(scheduledDateStr);
            
            // Use empty string if description is null
            if (description == null) {
                description = "";
            }
            
            MaintenanceTask task = new MaintenanceTask(plantId, userId, taskType, description, scheduledDate, "pending");
            System.out.println("Created maintenance task object");
            
            boolean success = maintenanceDAO.addMaintenanceTask(task);
            System.out.println("Maintenance task addition result: " + success);
            
            if (success) {
                response.getWriter().write("{\"success\": true, \"message\": \"Maintenance task added successfully\"}");
            } else {
                response.getWriter().write("{\"success\": false, \"message\": \"Failed to add maintenance task\"}");
            }
        } catch (NumberFormatException e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"success\": false, \"message\": \"Invalid plant ID format\"}");
        } catch (IllegalArgumentException e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"success\": false, \"message\": \"Invalid date format\"}");
        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"success\": false, \"message\": \"Error: " + e.getMessage().replace("\"", "'") + "\"}");
        }
    }
    
    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        System.out.println("DELETE request for maintenance task");
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("{\"success\": false, \"message\": \"Not logged in\"}");
            return;
        }
        
        int userId = (Integer) session.getAttribute("userId");
        String taskIdStr = request.getParameter("id");
        
        try {
            if (taskIdStr == null || taskIdStr.trim().isEmpty()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write("{\"success\": false, \"message\": \"Task ID is required\"}");
                return;
            }
            
            int taskId = Integer.parseInt(taskIdStr);
            boolean success = maintenanceDAO.deleteMaintenanceTask(taskId, userId);
            
            if (success) {
                response.getWriter().write("{\"success\": true, \"message\": \"Maintenance task deleted successfully\"}");
            } else {
                response.getWriter().write("{\"success\": false, \"message\": \"Failed to delete maintenance task\"}");
            }
        } catch (NumberFormatException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"success\": false, \"message\": \"Invalid task ID\"}");
        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"success\": false, \"message\": \"Error: " + e.getMessage() + "\"}");
        }
    }
    
    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        System.out.println("PUT request for maintenance task update");
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("{\"success\": false, \"message\": \"Not logged in\"}");
            return;
        }
        
        String taskIdStr = request.getParameter("id");
        String status = request.getParameter("status");
        
        try {
            if (taskIdStr == null || taskIdStr.trim().isEmpty()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write("{\"success\": false, \"message\": \"Task ID is required\"}");
                return;
            }
            
            if (status == null || status.trim().isEmpty()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write("{\"success\": false, \"message\": \"Status is required\"}");
                return;
            }
            
            int taskId = Integer.parseInt(taskIdStr);
            boolean success = maintenanceDAO.updateTaskStatus(taskId, status);
            
            if (success) {
                response.getWriter().write("{\"success\": true, \"message\": \"Task status updated successfully\"}");
            } else {
                response.getWriter().write("{\"success\": false, \"message\": \"Failed to update task status\"}");
            }
        } catch (NumberFormatException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"success\": false, \"message\": \"Invalid task ID\"}");
        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"success\": false, \"message\": \"Error: " + e.getMessage() + "\"}");
        }
    }
}
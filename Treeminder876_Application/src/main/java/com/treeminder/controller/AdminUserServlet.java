package com.treeminder.controller;


import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

import com.treeminder.dao.RegisterDAO;
import com.treeminder.model.Register;

/**
 * Servlet implementation class AdminUserServlet
 */
@WebServlet("/adminusers")
public class AdminUserServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        try {
            List<Register> users = RegisterDAO.listAll();
            JSONArray arr = new JSONArray();
            for (Register u : users) {
                JSONObject o = new JSONObject();
                o.put("id", u.getId());
                o.put("firstname", u.getFirstname());
                o.put("lastname", u.getLastname());
                o.put("username", u.getUsername());
                o.put("email", u.getEmail());
                o.put("role", u.getRole());
                o.put("mobile", u.getMobile());
                o.put("parish", u.getParish());
                o.put("nursery", u.getNursery());
                o.put("created_at", u.getCreated_at() == null ? JSONObject.NULL : u.getCreated_at().toString());
                o.put("lastLogin", JSONObject.NULL);
                o.put("timeSpentSeconds", 0);
                o.put("status", u.getStatus() != null ? u.getStatus() : "active");
                arr.put(o);
            }
            resp.getWriter().print(arr.toString());
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print("[]");
        }
    }
    
    // Handle user creation
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");
        
        // Debug: Print all received parameters
        System.out.println("=== USER CREATION REQUEST ===");
        java.util.Enumeration<String> paramNames = req.getParameterNames();
        while (paramNames.hasMoreElements()) {
            String paramName = paramNames.nextElement();
            System.out.println(paramName + ": " + req.getParameter(paramName));
        }
        
        try {
            String firstname = req.getParameter("firstname");
            String lastname = req.getParameter("lastname");
            String username = req.getParameter("username");
            String email = req.getParameter("email");
            String password = req.getParameter("password");
            String role = req.getParameter("role");
            String mobile = req.getParameter("mobile");
            String parish = req.getParameter("parish");
            String nursery = req.getParameter("nursery");

            // Validate required fields
            if (firstname == null || firstname.trim().isEmpty() ||
                lastname == null || lastname.trim().isEmpty() ||
                username == null || username.trim().isEmpty() ||
                email == null || email.trim().isEmpty() ||
                password == null || password.trim().isEmpty() ||
                role == null || role.trim().isEmpty()) {
                
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"All required fields (First Name, Last Name, Username, Email, Password, Role) must be filled\"}");
                return;
            }

            // Trim all inputs
            firstname = firstname.trim();
            lastname = lastname.trim();
            username = username.trim();
            email = email.trim();
            password = password.trim();
            role = role.trim();
            mobile = mobile != null ? mobile.trim() : null;
            parish = parish != null ? parish.trim() : null;
            nursery = nursery != null ? nursery.trim() : null;

            // Check if username already exists
            if (RegisterDAO.usernameExists(username)) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"Username already exists\"}");
                return;
            }

            // Check if email already exists
            if (RegisterDAO.emailExists(email)) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"Email already exists\"}");
                return;
            }

            System.out.println("Attempting to create user: " + username);
            
            // Create user
            boolean success = RegisterDAO.register(firstname, lastname, username, email, 
                                                 password, role, mobile, parish, nursery);

            if (success) {
                System.out.println("User created successfully: " + username);
                resp.getWriter().print("{\"success\": true, \"message\": \"User created successfully\"}");
            } else {
                System.out.println("Failed to create user: " + username);
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                resp.getWriter().print("{\"error\": \"Failed to create user in database\"}");
            }

        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print("{\"error\": \"Database error: " + e.getMessage().replace("\"", "'") + "\"}");
        }
    }

    // Handle user updates - MODIFIED VERSION
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");
        
        System.out.println("=== USER UPDATE REQUEST ===");
        java.util.Enumeration<String> paramNames = req.getParameterNames();
        while (paramNames.hasMoreElements()) {
            String paramName = paramNames.nextElement();
            System.out.println(paramName + ": " + req.getParameter(paramName));
        }
        
        String action = req.getParameter("action");
        
        // Handle activation/deactivation
        if (action != null && (action.equals("deactivate") || action.equals("activate"))) {
            handleUserStatus(req, resp);
            return;
        }
        
        // Handle profile updates
        try {
            String userId = req.getParameter("id");
            
            // Validate user ID
            if (userId == null || userId.trim().isEmpty()) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"User ID is required\"}");
                return;
            }

            int id = Integer.parseInt(userId.trim());
            
            // Get current user data from database first
            Register currentUser = RegisterDAO.getUserById(id);
            if (currentUser == null) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"User not found\"}");
                return;
            }

            // Use form values if provided, otherwise use current user data
            String firstname = getParameterOrDefault(req, "firstname", currentUser.getFirstname());
            String lastname = getParameterOrDefault(req, "lastname", currentUser.getLastname());
            String username = getParameterOrDefault(req, "username", currentUser.getUsername());
            String email = getParameterOrDefault(req, "email", currentUser.getEmail());
            String role = getParameterOrDefault(req, "role", currentUser.getRole());
            String mobile = getParameterOrDefault(req, "mobile", currentUser.getMobile());
            String parish = getParameterOrDefault(req, "parish", currentUser.getParish());
            String nursery = getParameterOrDefault(req, "nursery", currentUser.getNursery());
            String password = req.getParameter("password"); // Password is optional for updates

            // Validate required fields (using either form data or current data)
            if (firstname == null || firstname.trim().isEmpty() ||
                lastname == null || lastname.trim().isEmpty() ||
                username == null || username.trim().isEmpty() ||
                email == null || email.trim().isEmpty() ||
                role == null || role.trim().isEmpty()) {
                
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"All required fields must be filled\"}");
                return;
            }

            // Trim all inputs
            firstname = firstname.trim();
            lastname = lastname.trim();
            username = username.trim();
            email = email.trim();
            role = role.trim();
            mobile = mobile != null ? mobile.trim() : null;
            parish = parish != null ? parish.trim() : null;
            nursery = nursery != null ? nursery.trim() : null;
            password = password != null ? password.trim() : null;

            // Check if username already exists (excluding current user)
            if (RegisterDAO.usernameExists(username, id)) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"Username already exists\"}");
                return;
            }

            // Check if email already exists (excluding current user)
            if (RegisterDAO.emailExists(email, id)) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"Email already exists\"}");
                return;
            }

            System.out.println("Attempting to update user ID: " + id);
            System.out.println("Password provided: " + (password != null ? "YES" : "NO"));
            
            // Update user - pass null for password if not provided (so it won't be updated)
            boolean success = RegisterDAO.updateUser(id, firstname, lastname, username, email, 
                                                   password, role, mobile, parish, nursery);

            if (success) {
                System.out.println("User updated successfully: " + username);
                resp.getWriter().print("{\"success\": true, \"message\": \"User updated successfully\"}");
            } else {
                System.out.println("Failed to update user: " + username);
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                resp.getWriter().print("{\"error\": \"Failed to update user in database\"}");
            }

        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().print("{\"error\": \"Invalid user ID format\"}");
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print("{\"error\": \"Database error: " + e.getMessage().replace("\"", "'") + "\"}");
        }
    }

    // Helper method for status updates - ADD THIS METHOD
    private void handleUserStatus(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String userId = req.getParameter("id");
        String action = req.getParameter("action");
        
        if (userId == null || action == null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().print("{\"error\": \"User ID and action required\"}");
            return;
        }
        
        try {
            int id = Integer.parseInt(userId);
            boolean success = false;
            
            if ("deactivate".equals(action)) {
                success = RegisterDAO.deactivateUser(id);
            } else if ("activate".equals(action)) {
                success = RegisterDAO.activateUser(id);
            } else {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"Invalid action\"}");
                return;
            }
            
            if (success) {
                resp.getWriter().print("{\"success\": true, \"message\": \"User " + action + "d successfully\"}");
            } else {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"User not found\"}");
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print("{\"error\": \"Database error\"}");
        }
    }

    // Helper method to get parameter value or use default
    private String getParameterOrDefault(HttpServletRequest req, String paramName, String defaultValue) {
        String value = req.getParameter(paramName);
        return (value != null && !value.trim().isEmpty()) ? value : defaultValue;
    }
    
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        
        String userId = req.getParameter("id");
        if (userId == null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().print("{\"error\": \"User ID required\"}");
            return;
        }
        
        try {
            int id = Integer.parseInt(userId);
            boolean success = RegisterDAO.removeUser(id);
            
            if (success) {
                resp.getWriter().print("{\"success\": true}");
            } else {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"User not found\"}");
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print("{\"error\": \"Database error\"}");
        }
    }
}
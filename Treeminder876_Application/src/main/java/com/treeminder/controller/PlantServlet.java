

package com.treeminder.controller;



import java.io.IOException;
import java.sql.Date;
import java.util.List;

import com.google.gson.Gson;
import com.treeminder.dao.PlantDAO;
import com.treeminder.model.Plant;
import com.treeminder.model.Register;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

/**
 * Servlet implementation class PlantServlet
 */
@WebServlet("/custodian/plants")
@MultipartConfig(
    maxFileSize = 1024 * 1024 * 10, // 10MB
    maxRequestSize = 1024 * 1024 * 50 // 50MB
)
public class PlantServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    
    private PlantDAO plantDAO;
    private Gson gson;
    
    @Override
    public void init() throws ServletException {
        plantDAO = new PlantDAO();
        gson = new Gson();
    }
    
    // HANDLE ADMIN SUPPLIER REQUESTS
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        HttpSession session = request.getSession(false);
        if (session == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Not logged in");
            return;
        }
        
        // FIXED: Check for both possible session attribute names
        if (session.getAttribute("register") == null && 
            (session.getAttribute("user_id") == null && session.getAttribute("userId") == null)) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Not logged in");
            return;
        }
        
        Register user = (Register) session.getAttribute("register");
        String action = request.getParameter("action");
        
        try {
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            
            List<Plant> plants;
            
            // FIXED: Get user ID from either attribute
            int userId = 0;
            if (session.getAttribute("userId") != null) {
                userId = (Integer) session.getAttribute("userId");
            } else if (session.getAttribute("user_id") != null) {
                userId = (Integer) session.getAttribute("user_id");
            }
            
            // If admin supplier and requesting all plants
            if (user != null && "admin supplier".equalsIgnoreCase(user.getRole()) && "all".equals(action)) {
                plants = plantDAO.getAllPlants();
                System.out.println("Retrieved " + plants.size() + " plants for admin supplier");
            }
            // Regular user (custodian) gets their own plants
            else {
                plants = plantDAO.getPlantsByUserId(userId);
                System.out.println("Retrieved " + plants.size() + " plants for user: " + userId);
            }
            
            // Rest of your existing code...
            String plantsJson = gson.toJson(plants);
            response.getWriter().write(plantsJson);
            
        } catch (Exception e) {
            System.err.println("Error retrieving plants: " + e.getMessage());
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"error\": \"Failed to retrieve plants: " + e.getMessage() + "\"}");
        }
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            System.out.println("User not logged in for plant addition");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("{\"success\": false, \"message\": \"Not logged in\"}");
            return;
        }
        
        int userId = (Integer) session.getAttribute("userId");
        
        try {
            // Validate required fields
            String name = request.getParameter("name");
            String description = request.getParameter("description");
            String datePlantedStr = request.getParameter("datePlanted");
            
            if (name == null || name.trim().isEmpty() || 
                description == null || description.trim().isEmpty() ||
                datePlantedStr == null || datePlantedStr.trim().isEmpty()) {
                
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write("{\"success\": false, \"message\": \"Required fields are missing\"}");
                return;
            }
            
            String species = request.getParameter("species");
            String category = request.getParameter("category");
            String sourceOfSeedling = request.getParameter("sourceOfSeedling");
            String latitude = request.getParameter("latitude");
            String longitude = request.getParameter("longitude");
            String imageMetadata = request.getParameter("imageMetadata");
            
            System.out.println("Received plant data - Name: " + name + ", User ID: " + userId);
            
            Part imagePart = request.getPart("image");
            byte[] imageBytes = null;
            String originalFileName = null;
            
            if (imagePart != null && imagePart.getSize() > 0) {
                imageBytes = imagePart.getInputStream().readAllBytes();
                originalFileName = getFileName(imagePart);
                System.out.println("Image uploaded: " + originalFileName + ", Size: " + imageBytes.length);
            } else {
                System.out.println("No image uploaded or image is empty");
            }
            
            // Parse date
            Date datePlanted;
            try {
                datePlanted = Date.valueOf(datePlantedStr);
            } catch (IllegalArgumentException e) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write("{\"success\": false, \"message\": \"Invalid date format\"}");
                return;
            }
            
            // Parse coordinates
            Double lat = null;
            Double lng = null;
            try {
                lat = (latitude != null && !latitude.isEmpty()) ? Double.parseDouble(latitude) : null;
                lng = (longitude != null && !longitude.isEmpty()) ? Double.parseDouble(longitude) : null;
            } catch (NumberFormatException e) {
                System.err.println("Invalid coordinate format: " + e.getMessage());
            }
            
            Plant plant = new Plant(userId, name, species, category, lat, lng, 
                                  description, null, imageMetadata, datePlanted, sourceOfSeedling);
            
            boolean success = plantDAO.addPlant(plant, imageBytes, originalFileName);
            
            if (success) {
                System.out.println("Plant added successfully for user: " + userId);
                response.getWriter().write("{\"success\": true, \"message\": \"Plant added successfully\"}");
            } else {
                System.out.println("Failed to add plant for user: " + userId);
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                response.getWriter().write("{\"success\": false, \"message\": \"Failed to add plant to database\"}");
            }
        } catch (Exception e) {
            System.err.println("Error adding plant: " + e.getMessage());
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"success\": false, \"message\": \"Server error: " + e.getMessage().replace("\"", "'") + "\"}");
        }
    }
    
    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Not logged in");
            return;
        }
        
        int userId = (Integer) session.getAttribute("userId");
        String plantIdStr = request.getParameter("id");
        
        try {
            int plantId = Integer.parseInt(plantIdStr);
            boolean success = plantDAO.deletePlant(plantId, userId);
            
            response.setContentType("application/json");
            if (success) {
                response.getWriter().write("{\"success\": true, \"message\": \"Plant deleted successfully\"}");
            } else {
                response.getWriter().write("{\"success\": false, \"message\": \"Failed to delete plant\"}");
            }
        } catch (NumberFormatException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"success\": false, \"message\": \"Invalid plant ID\"}");
        }
    }
    
    private String getFileName(Part part) {
        String contentDisposition = part.getHeader("content-disposition");
        if (contentDisposition != null) {
            String[] tokens = contentDisposition.split(";");
            for (String token : tokens) {
                if (token.trim().startsWith("filename")) {
                    return token.substring(token.indexOf("=") + 2, token.length() - 1);
                }
            }
        }
        return "unknown";
    }
}
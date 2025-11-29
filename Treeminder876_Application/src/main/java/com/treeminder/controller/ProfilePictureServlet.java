package com.treeminder.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;

import com.treeminder.dao.DBConnection;
import com.treeminder.dao.RegisterDAO;

/**
 * Servlet implementation class ProfilePictureServlet
 */
@WebServlet("/custodian/profile-picture")
@MultipartConfig(
    maxFileSize = 5 * 1024 * 1024, // 5MB max file size
    maxRequestSize = 10 * 1024 * 1024 // 10MB max request size
)
public class ProfilePictureServlet extends HttpServlet {
   
    private static final long serialVersionUID = 1L;

    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        try {
            Part filePart = request.getPart("profilePicture");
            if (filePart == null || filePart.getSize() == 0) {
                response.setContentType("application/json");
                response.getWriter().write("{\"success\": false, \"message\": \"No file uploaded\"}");
                return;
            }

            int userId = (Integer) request.getSession().getAttribute("userId");
            
            // Convert InputStream to byte array
            byte[] imageData = convertInputStreamToByteArray(filePart.getInputStream());
            
            // Upload to blob storage and get URL
            String imageUrl = DBConnection.uploadProfilePicture(imageData, userId, getFileName(filePart));
            
            // Update user record in database
            RegisterDAO userDAO = new RegisterDAO();
            boolean success = userDAO.updateProfilePicture(userId, imageUrl);
            
            if (success) {
                response.setContentType("application/json");
                response.getWriter().write("{\"success\": true, \"profilePictureUrl\": \"" + imageUrl + "\"}");
            } else {
                response.setContentType("application/json");
                response.getWriter().write("{\"success\": false, \"message\": \"Failed to update profile picture\"}");
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.setContentType("application/json");
            response.getWriter().write("{\"success\": false, \"message\": \"Error: " + e.getMessage().replace("\"", "\\\"") + "\"}");
        }
    }
    
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        try {
            int userId = (Integer) request.getSession().getAttribute("userId");
            RegisterDAO userDAO = new RegisterDAO();
            String profilePicture = userDAO.getProfilePicture(userId);
            
            response.setContentType("application/json");
            if (profilePicture != null) {
                response.getWriter().write("{\"profilePicture\": \"" + profilePicture + "\"}");
            } else {
                response.getWriter().write("{\"profilePicture\": null}");
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.setContentType("application/json");
            response.getWriter().write("{\"profilePicture\": null}");
        }
    }
    
    private String getFileName(Part part) {
        String contentDisp = part.getHeader("content-disposition");
        if (contentDisp == null) {
            return "profile.jpg";
        }
        
        String[] tokens = contentDisp.split(";");
        for (String token : tokens) {
            if (token.trim().startsWith("filename")) {
                String fileName = token.substring(token.indexOf("=") + 2, token.length() - 1);
                return fileName.isEmpty() ? "profile.jpg" : fileName;
            }
        }
        return "profile.jpg";
    }
    
    private byte[] convertInputStreamToByteArray(InputStream inputStream) throws IOException {
        try {
            return inputStream.readAllBytes();
        } catch (IOException e) {
            throw new IOException("Failed to read image data", e);
        }
    }
}
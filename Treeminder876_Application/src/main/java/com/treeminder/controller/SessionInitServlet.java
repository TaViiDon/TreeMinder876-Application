

package com.treeminder.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import com.google.gson.Gson;
import com.treeminder.dao.RegisterDAO;

import java.util.HashMap;
import java.util.Map;

@WebServlet("/session/init")
public class SessionInitServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        Map<String, Object> sessionData = new HashMap<>();

        //refreshSession(session,request);
        
        if (session != null) {
        	
        	Integer userId = (Integer) session.getAttribute("userId");
            sessionData.put("isLoggedIn", true);
            sessionData.put("userId", session.getAttribute("userId"));
            sessionData.put("username", session.getAttribute("username"));
            sessionData.put("firstname", session.getAttribute("firstname"));
            sessionData.put("lastname", session.getAttribute("lastname"));
            sessionData.put("role", session.getAttribute("role"));
            sessionData.put("email", session.getAttribute("email"));
            
            // Load profile picture from database
            if (userId != null) {
                try {
                    RegisterDAO userDAO = new RegisterDAO();
                    String profilePicture = userDAO.getProfilePicture(userId);
                    sessionData.put("profilePicture", profilePicture != null ? profilePicture : "");
                    
                    // Also update session with profile picture for future requests
                    session.setAttribute("profilePicture", profilePicture);
                    
                    System.out.println("Loaded profile picture for user " + userId + ": " + profilePicture);
                } catch (Exception e) {
                    System.err.println("Error loading profile picture for user " + userId + ": " + e.getMessage());
                    sessionData.put("profilePicture", "");
                    session.setAttribute("profilePicture", "");
                }
            } else {
                sessionData.put("profilePicture", "");
                session.setAttribute("profilePicture", "");
            }
            
        } else {
        	refreshSession(session,request);//Andrei added 24/11/2025 - at 2:15 a.m 
            sessionData.put("isLoggedIn", false);
        }
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(new Gson().toJson(sessionData));
    }
    
    private void refreshSession(HttpSession session, HttpServletRequest request) {
    	if (session != null) {
    	    session.invalidate();  // Destroys old session and removes JSESSIONID cookie
    	    request.getSession(true);
    	}
    }
}
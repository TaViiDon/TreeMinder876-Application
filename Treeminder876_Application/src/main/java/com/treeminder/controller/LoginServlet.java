
package com.treeminder.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;

import com.treeminder.dao.RegisterDAO;
import com.treeminder.dao.User_activityDAO;
import com.treeminder.model.Register;

/**
 * Servlet implementation class LoginServlet
 */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
	
	  protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
	       
		  req.setCharacterEncoding("UTF-8");
	        String username = req.getParameter("username");
	        String password = req.getParameter("password");
	        try {
	        	Register reg = RegisterDAO.validate(username, password);
	        	
	            if (reg != null) {
	                HttpSession session = req.getSession();
	                session.setAttribute("register", reg);
	                session.setAttribute("userId", reg.getId());
	                session.setAttribute("username", reg.getUsername());
	                session.setAttribute("firstname", reg.getFirstname());
	                session.setAttribute("lastname", reg.getLastname());
	                session.setAttribute("role", reg.getRole());
	                session.setAttribute("email", reg.getEmail());
	                session.setMaxInactiveInterval(30*60); // 30 minutes

	             // After setting session attributes
	             try {
	                 User_activityDAO.logLogin(reg.getId());
	                 System.out.println("Logged login activity for user: " + reg.getUsername());
	             } catch (SQLException e) {
	                 System.err.println("Failed to log login activity: " + e.getMessage());
	                 // Don't fail the login if activity logging fails
	             }

	                
	                // write activity log (user_activity table)
	                //User_activityDAO.logLogin(reg.getId());

	                // redirect by role with proper differentiation
	                String role = reg.getRole();
	                if ("admin".equalsIgnoreCase(role)) {
	                    resp.sendRedirect(req.getContextPath() + "/AdminDashboard.html");
	                } else if ("admin supplier".equalsIgnoreCase(role)) {
	                    resp.sendRedirect(req.getContextPath() + "/AdminSupplier.html");
	                } else {
	                    resp.sendRedirect(req.getContextPath() + "/CustodianDashboard.html");
	                }
	            } else {
	                resp.sendRedirect(req.getContextPath() + "/LoginPage.html?error=invalid");
	            }
	        } catch (Exception e) {
	            e.printStackTrace();
	            resp.sendRedirect(req.getContextPath() + "/LoginPage.html?error=server");
	        }
	    }
	}
package com.treeminder.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

import com.treeminder.dao.InventoryDAO;
import com.treeminder.model.Inventory;



@WebServlet("/inventory")
public class InventoryServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private InventoryDAO dao = new InventoryDAO();

    // ==========================
    // GET — Returns HTML table
    // ==========================
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

    	 response.setContentType("text/html");
    	    PrintWriter out = response.getWriter();
    	    
    	    String contextPath = request.getContextPath();

    	    List<Inventory> list = dao.getAll();

    	    out.println("<table border='1' width='100%' style='border-collapse: collapse;'>");
    	    out.println("<tr>"
    	            + "<th>ID</th>"
    	            + "<th>Name</th>"
    	            + "<th>Type</th>"
    	            + "<th>Quantity</th>"
    	            + "<th>Cost</th>"
    	            + "<th>Total Value</th>"
    	            + "<th>Actions</th>"
    	            + "</tr>");

    	    for (Inventory i : list) {
    	        double totalValue = i.getCost() * i.getQuantity();

    	        out.println("<tr>");
    	        out.println("<td>" + i.getId() + "</td>");
    	        out.println("<td>" + i.getPlantName() + "</td>");
    	        out.println("<td>" + i.getPlantType() + "</td>");
    	        out.println("<td>" + i.getQuantity() + "</td>");
    	        out.println("<td>$" + String.format("%.2f", i.getCost()) + "</td>");
    	        out.println("<td>$" + String.format("%.2f", totalValue) + "</td>");

    	        out.println("<td>"
    	                + "<a href='" + contextPath + "/inventory-edit?id=" + i.getId() + "' target='_top'>Edit</a> | "
    	                + "<a href='" + contextPath + "/inventory-delete?id=" + i.getId() + "' onclick='return confirm(\"Are you sure?\")' target='_top'>Delete</a>"
    	                + "</td>");
    	        out.println("</tr>");
    	    }

    	    out.println("</table>");
    	}

    // ==========================
    // POST — Add Inventory Item
    // ==========================
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String plantName = request.getParameter("plantName");
        String plantType = request.getParameter("plantType");
        int quantity = Integer.parseInt(request.getParameter("quantity"));
        double cost = Double.parseDouble(request.getParameter("cost"));

        Inventory item = new Inventory();
        item.setPlantName(plantName);
        item.setPlantType(plantType);
        item.setQuantity(quantity);
        item.setCost(cost);

        dao.addItem(item);

        // Use context-relative path for redirect
        response.sendRedirect(request.getContextPath() + "/Inventory.html");
    }
}

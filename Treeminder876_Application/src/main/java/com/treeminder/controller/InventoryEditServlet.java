package com.treeminder.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;

import com.treeminder.dao.InventoryDAO;
import com.treeminder.model.Inventory;



@WebServlet("/inventory-edit")
public class InventoryEditServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
    private InventoryDAO dao = new InventoryDAO();

    // SHOW THE EDIT FORM
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        resp.setContentType("text/html");
        PrintWriter out = resp.getWriter();

        int id = Integer.parseInt(req.getParameter("id"));
        Inventory item = dao.getById(id);

        if (item == null) {
            out.println("<h3>Item not found.</h3>");
            return;
        }

        out.println("<html><head><title>Edit Item</title>");
        out.println("<link rel='stylesheet' href='" + req.getContextPath() + "/css/AdminSupplier.css'>");
        out.println("</head><body>");

        out.println("<div class='dashboard-container'>");
        out.println("<h2>Edit Inventory Item</h2>");

        out.println("<form method='POST' action='" + req.getContextPath() + "/inventory-edit'>");

        out.println("<input type='hidden' name='id' value='" + item.getId() + "'>");

        out.println("<input name='plantName' value='" + item.getPlantName() + "' required>");
        out.println("<input name='plantType' value='" + item.getPlantType() + "' required>");
        out.println("<input name='quantity' type='number' value='" + item.getQuantity() + "' required>");
        out.println("<input name='cost' type='number' step='0.01' value='" + item.getCost() + "' required>");

        out.println("<button type='submit'>Update</button>");
        out.println("</form>");
        out.println("</div>");

        out.println("</body></html>");
    }

    // SAVE THE UPDATED ITEM
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        Inventory item = new Inventory();
        item.setId(Integer.parseInt(req.getParameter("id")));
        item.setPlantName(req.getParameter("plantName"));
        item.setPlantType(req.getParameter("plantType"));
        item.setQuantity(Integer.parseInt(req.getParameter("quantity")));
        item.setCost(Double.parseDouble(req.getParameter("cost")));

        dao.updateItem(item);

        // Use context-relative path
        resp.sendRedirect(req.getContextPath() + "/Inventory.html");
    }
}

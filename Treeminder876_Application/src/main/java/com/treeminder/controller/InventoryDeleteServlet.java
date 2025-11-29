package com.treeminder.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

import com.treeminder.dao.InventoryDAO;

@WebServlet("/inventory-delete")
public class InventoryDeleteServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private InventoryDAO dao = new InventoryDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int id = Integer.parseInt(req.getParameter("id"));
        dao.deleteItem(id);

        // Use context-relative path
        resp.sendRedirect(req.getContextPath() + "/Inventory.html");
    }
}
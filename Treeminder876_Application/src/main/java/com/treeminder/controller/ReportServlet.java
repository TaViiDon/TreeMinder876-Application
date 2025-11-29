package com.treeminder.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

import com.treeminder.dao.DeliveryDAO;
import com.treeminder.dao.InventoryDAO;
import com.treeminder.model.Delivery;
import com.treeminder.model.Inventory;


@WebServlet("/reports")
public class ReportServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
    InventoryDAO invDao = new InventoryDAO();
    DeliveryDAO delDao = new DeliveryDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        resp.setContentType("text/html");
        PrintWriter out = resp.getWriter();

        List<Inventory> inv = invDao.getAll();
        List<Delivery> del = delDao.getAll();

        int totalQty = 0;
        double totalCost = 0.0;

        for (Inventory i : inv) {
            totalQty += i.getQuantity();
            totalCost += (i.getCost() * i.getQuantity());
        }

        int totalDelivered = 0;
        int totalPlanted = 0;

        for (Delivery d : del) {
            if (d.getDeliveryType().equals("incoming"))
                totalDelivered += d.getQuantity();
            else
                totalPlanted += d.getQuantity();
        }

        out.println("<h2>System Reports</h2>");
        out.println("<p>Total Plants in Inventory: " + totalQty + "</p>");
        out.println("<p>Total Inventory Value: $" + totalCost + "</p>");
        out.println("<p>Total Delivered to Custodians: " + totalPlanted + "</p>");
        out.println("<p>Total Incoming Shipments: " + totalDelivered + "</p>");
    }
}

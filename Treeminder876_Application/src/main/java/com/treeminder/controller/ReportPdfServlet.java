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



@WebServlet("/report-pdf")
public class ReportPdfServlet extends HttpServlet {
	
	private static final long serialVersionUID = 1L;
    InventoryDAO invDao = new InventoryDAO();
    DeliveryDAO delDao = new DeliveryDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        resp.setContentType("application/octet-stream");
        resp.setHeader("Content-Disposition", "attachment; filename=report.txt");

        PrintWriter out = resp.getWriter();

        List<Inventory> inv = invDao.getAll();
        List<Delivery> del = delDao.getAll();

        out.println("TREE-MINDER REPORT");
        out.println("=======================");
        out.println("Inventory Items: " + inv.size());
        out.println("Deliveries Logged: " + del.size());
        out.println("=======================");
        out.println("\nINVENTORY LIST:\n");

        for (Inventory i : inv) {
            out.println(i.getId() + " - " + i.getPlantName() + " (" + i.getQuantity() + ")");
        }

        out.println("\nDELIVERIES:\n");
        for (Delivery d : del) {
            out.println(d.getId() + " - " + d.getPlantName() + " - " + d.getQuantity());
        }
    }
}

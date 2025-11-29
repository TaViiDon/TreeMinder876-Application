package com.treeminder.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

import com.treeminder.dao.DeliveryDAO;
import com.treeminder.model.Delivery;




@WebServlet("/deliveries")
public class DeliveryServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
    DeliveryDAO dao = new DeliveryDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        resp.setContentType("text/html");
        PrintWriter out = resp.getWriter();

        List<Delivery> list = dao.getAll();

        out.println("<table border='1' width='100%' style='border-collapse: collapse;'>");
        out.println("<tr>"
                + "<th>ID</th>"
                + "<th>Plant Name</th>"
                + "<th>Quantity</th>"
                + "<th>Type</th>"
                + "<th>Delivered By</th>"
                + "<th>Date</th>"
                + "</tr>");

        for (Delivery d : list) {
            out.println("<tr>");
            out.println("<td>" + d.getId() + "</td>");
            out.println("<td>" + d.getPlantName() + "</td>");
            out.println("<td>" + d.getQuantity() + "</td>");
            out.println("<td>" + d.getDeliveryType() + "</td>");
            out.println("<td>" + d.getDeliveredBy() + "</td>");
            out.println("<td>" + d.getDeliveryDate() + "</td>");
            out.println("</tr>");
        }

        out.println("</table>");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        Delivery d = new Delivery();
        d.setPlantName(req.getParameter("plantName"));
        d.setQuantity(Integer.parseInt(req.getParameter("quantity")));
        d.setDeliveryType(req.getParameter("deliveryType"));
        d.setDeliveredBy(req.getParameter("deliveredBy"));

        dao.addDelivery(d);

        resp.sendRedirect("/TreeMinder876/admin/deliveries.html");
    }
}

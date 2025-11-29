package com.treeminder.dao;

import java.sql.*;
import java.util.*;

import com.treeminder.model.Delivery;

public class DeliveryDAO {

    public void addDelivery(Delivery d) {
        String sql = "INSERT INTO deliveries (plant_name, quantity, delivery_type, delivered_by) VALUES (?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, d.getPlantName());
            ps.setInt(2, d.getQuantity());
            ps.setString(3, d.getDeliveryType());
            ps.setString(4, d.getDeliveredBy());
            ps.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public List<Delivery> getAll() {
        List<Delivery> list = new ArrayList<>();
        String sql = "SELECT * FROM deliveries ORDER BY delivery_date DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Delivery d = new Delivery();
                d.setId(rs.getInt("id"));
                d.setPlantName(rs.getString("plant_name"));
                d.setQuantity(rs.getInt("quantity"));
                d.setDeliveryType(rs.getString("delivery_type"));
                d.setDeliveredBy(rs.getString("delivered_by"));
                d.setDeliveryDate(rs.getString("delivery_date"));
                list.add(d);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }
}

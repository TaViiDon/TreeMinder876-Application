package com.treeminder.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.treeminder.model.Inventory;


public class InventoryDAO {

    // --- Add new plant record ---
    public void addItem(Inventory item) {
        String sql = "INSERT INTO inventory (plant_name, plant_type, quantity, cost, last_updated) VALUES (?, ?, ?, ?, NOW())";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, item.getPlantName());
            ps.setString(2, item.getPlantType());
            ps.setInt(3, item.getQuantity());
            ps.setDouble(4, item.getCost());
            ps.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
            System.err.println("Error inserting new inventory item: " + e.getMessage());
        }
    }

    // --- Retrieve all items ---
    public List<Inventory> getAllItems() {
        List<Inventory> list = new ArrayList<>();
        String sql = "SELECT id, plant_name, plant_type, quantity, cost, last_updated FROM inventory";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Inventory item = new Inventory();
                item.setId(rs.getInt("id"));
                item.setPlantName(rs.getString("plant_name"));
                item.setPlantType(rs.getString("plant_type"));
                item.setQuantity(rs.getInt("quantity"));
                item.setCost(rs.getDouble("cost"));
                item.setLastUpdated(rs.getTimestamp("last_updated"));
                list.add(item);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            System.err.println("Error fetching inventory list: " + e.getMessage());
        }

        return list;
    }

    // --- delete method ---
    public void deleteItem(int id) {
        String sql = "DELETE FROM inventory WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
            System.err.println("Error deleting inventory item: " + e.getMessage());
        }
    }

    // --- update method ---
    public void updateItem(Inventory item) {
        String sql = "UPDATE inventory SET plant_name=?, plant_type=?, quantity=?, cost=?, last_updated=NOW() WHERE id=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, item.getPlantName());
            ps.setString(2, item.getPlantType());
            ps.setInt(3, item.getQuantity());
            ps.setDouble(4, item.getCost());
            ps.setInt(5, item.getId());
            ps.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
            System.err.println("Error updating inventory item: " + e.getMessage());
        }
    }
    public List<Inventory> getAll() {
        List<Inventory> list = new ArrayList<>();
        String sql = "SELECT id, plant_name, plant_type, quantity, cost, last_updated FROM inventory ORDER BY id DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Inventory item = new Inventory();
                item.setId(rs.getInt("id"));
                item.setPlantName(rs.getString("plant_name"));
                item.setPlantType(rs.getString("plant_type"));
                item.setQuantity(rs.getInt("quantity"));
                item.setCost(rs.getDouble("cost"));
                item.setLastUpdated(rs.getTimestamp("last_updated"));
                list.add(item);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            System.err.println("Error fetching inventory list: " + e.getMessage());
        }

        return list;
    }
    
    public Inventory getById(int id) {
        Inventory item = null;

        String sql = "SELECT * FROM inventory WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                item = new Inventory();
                item.setId(rs.getInt("id"));
                item.setPlantName(rs.getString("plant_name"));
                item.setPlantType(rs.getString("plant_type"));
                item.setQuantity(rs.getInt("quantity"));
                item.setCost(rs.getDouble("cost"));
                item.setLastUpdated(rs.getTimestamp("last_updated"));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return item;
    }

    

}

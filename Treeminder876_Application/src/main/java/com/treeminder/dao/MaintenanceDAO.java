package com.treeminder.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import com.treeminder.model.MaintenanceTask;

public class MaintenanceDAO {
    private Connection connection;
    
    public MaintenanceDAO() {
        try {
            this.connection = DBConnection.getConnection();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to obtain DB connection", e);
        }
    }
    
    public boolean addMaintenanceTask(MaintenanceTask task) {
        String sql = "INSERT INTO maintenance_tasks (plant_id, user_id, task_type, description, scheduled_date, status) " +
                    "VALUES (?, ?, ?, ?, ?, ?)";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, task.getPlantId());
            stmt.setInt(2, task.getUserId());
            stmt.setString(3, task.getTaskType());
            stmt.setString(4, task.getDescription());
            stmt.setDate(5, task.getScheduledDate());
            stmt.setString(6, task.getStatus());
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    public List<MaintenanceTask> getMaintenanceTasksByUserId(int userId) {
        List<MaintenanceTask> tasks = new ArrayList<>();
        String sql = "SELECT mt.*, p.name as plant_name FROM maintenance_tasks mt " +
                    "LEFT JOIN plants p ON mt.plant_id = p.id " +
                    "WHERE mt.user_id = ? ORDER BY mt.scheduled_date DESC, mt.status";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                MaintenanceTask task = new MaintenanceTask();
                task.setId(rs.getInt("id"));
                task.setPlantId(rs.getInt("plant_id"));
                task.setUserId(rs.getInt("user_id"));
                task.setTaskType(rs.getString("task_type"));
                task.setDescription(rs.getString("description"));
                task.setScheduledDate(rs.getDate("scheduled_date"));
                task.setCompletedDate(rs.getDate("completed_date"));
                task.setStatus(rs.getString("status"));
                task.setCreatedAt(rs.getTimestamp("created_at"));
                task.setPlant_name(rs.getString("plant_name")); 
                
                tasks.add(task);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return tasks;
    }
    
    public boolean deleteMaintenanceTask(int taskId, int userId) {
        String sql = "DELETE FROM maintenance_tasks WHERE id = ? AND user_id = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, taskId);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    public boolean updateTaskStatus(int taskId, String status) {
        String sql = "UPDATE maintenance_tasks SET status = ?, completed_date = ? WHERE id = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, status);
            
            if ("completed".equals(status)) {
                stmt.setDate(2, new Date(System.currentTimeMillis()));
            } else {
                stmt.setNull(2, Types.DATE);
            }
            
            stmt.setInt(3, taskId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
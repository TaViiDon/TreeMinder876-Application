package com.treeminder.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import com.treeminder.model.Plant;
import com.treeminder.util.MetadataExtractorUtil;

public class PlantDAO {
    private Connection connection;
    
    public PlantDAO() {
        try {
            this.connection = DBConnection.getConnection();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get database connection", e);
        }
    }
    
 //METHOD TO GET ALL PLANTS
    public List<Plant> getAllPlants() {
        List<Plant> plants = new ArrayList<>();
        String sql = "SELECT p.* FROM plants p ORDER BY p.date_planted DESC";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Plant plant = extractPlantFromResultSet(rs);
                plants.add(plant);
            }
            
            System.out.println("Retrieved " + plants.size() + " plants from all users");
            
            // Debug: Print coordinates
            for (Plant plant : plants) {
                System.out.println("Plant ID: " + plant.getId() + 
                    ", Lat: " + plant.getLocationLat() + 
                    ", Lng: " + plant.getLocationLng());
            }
            
        } catch (SQLException e) {
            System.err.println("Error retrieving all plants: " + e.getMessage());
            e.printStackTrace();
        }
        
        return plants;
    }
    
    
    
    public boolean addPlant(Plant plant, byte[] imageData, String originalFileName) {
        Connection conn = null;
        boolean success = false;
        
        try {
            conn = connection;
            conn.setAutoCommit(false); // Start transaction
            
            // Extract metadata
            String metadataJson = null;
            Double extractedLat = null;
            Double extractedLng = null;

            if (imageData != null && imageData.length > 0) {
                MetadataExtractorUtil.MetadataResult result = MetadataExtractorUtil.extractMetadata(imageData);
                metadataJson = result.getMetadataJson();
                extractedLat = result.getLatitude();
                extractedLng = result.getLongitude();
            }

            // Set location from metadata if needed
            if ((plant.getLocationLat() == null || plant.getLocationLng() == null) && extractedLat != null && extractedLng != null) {
                plant.setLocationLat(extractedLat);
                plant.setLocationLng(extractedLng);
            }

            String sql = "INSERT INTO plants (user_id, name, species, category, location_lat, location_lng, " +
                        "description, image_url, image_metadata, date_planted, source_of_seedling) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

            try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                int paramIndex = 1;
                stmt.setInt(paramIndex++, plant.getUserId());
                stmt.setString(paramIndex++, plant.getName());
                stmt.setString(paramIndex++, plant.getSpecies());
                stmt.setString(paramIndex++, plant.getCategory());

                // Set location
                if (plant.getLocationLat() != null) {
                    stmt.setDouble(paramIndex++, plant.getLocationLat());
                } else {
                    stmt.setNull(paramIndex++, Types.DOUBLE);
                }

                if (plant.getLocationLng() != null) {
                    stmt.setDouble(paramIndex++, plant.getLocationLng());
                } else {
                    stmt.setNull(paramIndex++, Types.DOUBLE);
                }

                stmt.setString(paramIndex++, plant.getDescription());
                
                // Set temporary image URL - will update after upload
                String tempImageUrl = "pending_upload";
                stmt.setString(paramIndex++, tempImageUrl);

                // Set image metadata
                if (metadataJson != null) {
                    stmt.setString(paramIndex++, metadataJson);
                } else {
                    stmt.setNull(paramIndex++, Types.VARCHAR);
                }

                stmt.setDate(paramIndex++, plant.getDatePlanted());
                stmt.setString(paramIndex++, plant.getSourceOfSeedling());

                System.out.println("Executing SQL: " + sql);
                System.out.println("With user ID: " + plant.getUserId());

                int affectedRows = stmt.executeUpdate();

                if (affectedRows > 0) {
                    ResultSet generatedKeys = stmt.getGeneratedKeys();
                    if (generatedKeys.next()) {
                        int plantId = generatedKeys.getInt(1);
                        
                        // Upload image if provided
                        if (imageData != null && imageData.length > 0) {
                            try {
                                String imageUrl = DBConnection.uploadPlantImage(
                                    imageData, plant.getUserId(), plantId, originalFileName);
                                
                                // Update the plant record with the actual image URL
                                if (updatePlantImageUrl(plantId, imageUrl, conn)) {
                                    conn.commit(); // Commit transaction
                                    success = true;
                                    System.out.println("Plant added successfully with image, ID: " + plantId);
                                } else {
                                    conn.rollback(); // Rollback if update fails
                                    System.err.println("Failed to update plant image URL");
                                }
                            } catch (Exception uploadError) {
                                conn.rollback(); // Rollback if upload fails
                                System.err.println("Image upload failed: " + uploadError.getMessage());
                                uploadError.printStackTrace();
                            }
                        } else {
                            // No image, just commit
                            conn.commit();
                            success = true;
                            System.out.println("Plant added successfully without image, ID: " + plantId);
                        }
                    }
                }
            }
        } catch (SQLException e) {
            try {
                if (conn != null) conn.rollback();
            } catch (SQLException rollbackEx) {
                System.err.println("Rollback failed: " + rollbackEx.getMessage());
            }
            System.err.println("SQL Error adding plant: " + e.getMessage());
            e.printStackTrace();
        } finally {
            try {
                if (conn != null) conn.setAutoCommit(true); // Reset auto-commit
            } catch (SQLException e) {
                System.err.println("Error resetting auto-commit: " + e.getMessage());
            }
        }
        
        return success;
    }

    // Update the helper method to accept connection
    private boolean updatePlantImageUrl(int plantId, String imageUrl, Connection conn) {
        String sql = "UPDATE plants SET image_url = ? WHERE id = ?";
        
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, imageUrl);
            stmt.setInt(2, plantId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error updating plant image URL: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    private boolean updatePlantImageUrl(int plantId, String imageUrl) {
        String sql = "UPDATE plants SET image_url = ? WHERE id = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, imageUrl);
            stmt.setInt(2, plantId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    public List<Plant> getPlantsByUserId(int userId) {
        List<Plant> plants = new ArrayList<>();
        String sql = "SELECT * FROM plants WHERE user_id = ? ORDER BY date_planted DESC";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Plant plant = extractPlantFromResultSet(rs);
                plants.add(plant);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return plants;
    }
    
    public boolean deletePlant(int plantId, int userId) {
        // First get the plant to find the image URL
        Plant plant = getPlantById(plantId);
        if (plant == null || plant.getUserId() != userId) {
            return false;
        }
        
        // BLOB STORAGE DELETION
        
        // Delete image from blob storage if exists
        if (plant.getImageUrl() != null) {
            DBConnection.deleteImage(plant.getImageUrl());
        }
        
        
        // Delete plant from database
        String sql = "DELETE FROM plants WHERE id = ? AND user_id = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, plantId);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    private Plant getPlantById(int plantId) {
        String sql = "SELECT * FROM plants WHERE id = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, plantId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return extractPlantFromResultSet(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return null;
    }
    
    private Plant extractPlantFromResultSet(ResultSet rs) throws SQLException {
        Plant plant = new Plant();
        plant.setId(rs.getInt("id"));
        plant.setUserId(rs.getInt("user_id"));
        plant.setName(rs.getString("name"));
        plant.setSpecies(rs.getString("species"));
        plant.setCategory(rs.getString("category"));
        
        // Handle potential null values for location
        Object latObj = rs.getObject("location_lat");
        Object lngObj = rs.getObject("location_lng");
        
        plant.setLocationLat(latObj != null ? rs.getDouble("location_lat") : null);
        plant.setLocationLng(lngObj != null ? rs.getDouble("location_lng") : null);
        
        plant.setDescription(rs.getString("description"));
        plant.setImageUrl(rs.getString("image_url"));
        plant.setImageMetadata(rs.getString("image_metadata"));
        plant.setDatePlanted(rs.getDate("date_planted"));
        plant.setSourceOfSeedling(rs.getString("source_of_seedling"));
        plant.setCreatedAt(rs.getTimestamp("created_at"));
        
        return plant;
    }
}
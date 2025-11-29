package com.treeminder.model;

import java.sql.Date;
import java.sql.Timestamp;

public class Plant {
    private int id;
    private int user_id;
    private String name;
    private String species;
    private String category;
    private Double locationLat;
    private Double locationLng;
    private String description;
    private String imageUrl; // Changed from byte[] to String URL
    private String imageMetadata;
    private Date datePlanted;
    private String sourceOfSeedling;
    private Timestamp createdAt;
    
    // Constructors
    public Plant() {}
    
    public Plant(int user_id, String name, String species, String category, 
                Double locationLat, Double locationLng, String description, 
                String imageUrl, String imageMetadata, Date datePlanted, String sourceOfSeedling) {
        this.user_id = user_id;
        this.name = name;
        this.species = species;
        this.category = category;
        this.locationLat = locationLat;
        this.locationLng = locationLng;
        this.description = description;
        this.imageUrl = imageUrl;
        this.imageMetadata = imageMetadata;
        this.datePlanted = datePlanted;
        this.sourceOfSeedling = sourceOfSeedling;
    }
    
    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    
    public int getUserId() { return user_id; }
    public void setUserId(int user_id) { this.user_id = user_id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getSpecies() { return species; }
    public void setSpecies(String species) { this.species = species; }
    
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    
    public Double getLocationLat() { return locationLat; }
    public void setLocationLat(Double locationLat) { this.locationLat = locationLat; }
    
    public Double getLocationLng() { return locationLng; }
    public void setLocationLng(Double locationLng) { this.locationLng = locationLng; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    
    public String getImageMetadata() { return imageMetadata; }
    public void setImageMetadata(String imageMetadata) { this.imageMetadata = imageMetadata; }
    
    public Date getDatePlanted() { return datePlanted; }
    public void setDatePlanted(Date datePlanted) { this.datePlanted = datePlanted; }
    
    public String getSourceOfSeedling() { return sourceOfSeedling; }
    public void setSourceOfSeedling(String sourceOfSeedling) { this.sourceOfSeedling = sourceOfSeedling; }
    
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
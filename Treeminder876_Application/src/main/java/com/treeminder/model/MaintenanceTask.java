 package com.treeminder.model;

import java.sql.Date;
import java.sql.Timestamp;

public class MaintenanceTask {
    private int id;
    private int plant_id;
    private int user_id;
    private String taskType;
    private String description;
    private Date scheduledDate;
    private Date completedDate;
    private String status;
    private Timestamp createdAt;
    private String plant_name;
    
    // Constructors
    public MaintenanceTask() {}
    
    public MaintenanceTask(int plant_id, int user_id, String taskType, String description, 
                          Date scheduledDate, String status) {
        this.plant_id = plant_id;
        this.user_id = user_id;
        this.taskType = taskType;
        this.description = description;
        this.scheduledDate = scheduledDate;
        this.status = status;
    }
     
    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    
    public int getPlantId() { return plant_id; }
    public void setPlantId(int plantId) { this.plant_id = plantId; }
    
    public int getUserId() { return user_id; }
    public void setUserId(int user_id) { this.user_id = user_id; }
    
    public String getTaskType() { return taskType; }
    public void setTaskType(String taskType) { this.taskType = taskType; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public Date getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(Date scheduledDate) { this.scheduledDate = scheduledDate; }
    
    public Date getCompletedDate() { return completedDate; }
    public void setCompletedDate(Date completedDate) { this.completedDate = completedDate; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

	public String getPlant_name() {
		return plant_name;
	}

	public void setPlant_name(String plant_name) {
		this.plant_name = plant_name;
	}

	
}
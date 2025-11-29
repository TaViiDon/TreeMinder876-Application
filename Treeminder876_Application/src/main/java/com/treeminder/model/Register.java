package com.treeminder.model;

import java.time.LocalDateTime;

public class Register {
	 private int id;
	    private String firstname;
	    private String lastname;
	    private String username;
	    private String email;
	    private String role;
	    private String mobile;
	    private String parish;
	    private String nursery;
	    private String profilePicture;
	    private String status; 
	    private LocalDateTime created_at;

	    // Default constructor
	    public Register() {
	        // Empty constructor for DAO to use
	    }

	    // Getters and Setters
	    public int getId() { return id; }
	    public void setId(int id) { this.id = id; }

	    public String getFirstname() { return firstname; }
	    public void setFirstname(String firstname) { this.firstname = firstname; }

	    public String getLastname() { return lastname; }
	    public void setLastname(String lastname) { this.lastname = lastname; }

	    public String getUsername() { return username; }
	    public void setUsername(String username) { this.username = username; }

	    public String getEmail() { return email; }
	    public void setEmail(String email) { this.email = email; }

	    public String getRole() { return role; }
	    public void setRole(String role) { this.role = role; }

	    public String getMobile() { return mobile; }
	    public void setMobile(String mobile) { this.mobile = mobile; }

	    public String getParish() { return parish; }
	    public void setParish(String parish) { this.parish = parish; }

	    public String getNursery() { return nursery; }
	    public void setNursery(String nursery) { this.nursery = nursery; }

	    public LocalDateTime getCreated_at() { return created_at; }
	    public void setCreated_at(LocalDateTime created_at) { this.created_at = created_at; }

		public String getProfilePicture() {
			return profilePicture;
		}

		public void setProfilePicture(String profilePicture) {
			this.profilePicture = profilePicture;
		}

		public String getStatus() {
			return status;
		}

		public void setStatus(String status) {
			this.status = status;
		}
	    }
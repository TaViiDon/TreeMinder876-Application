package com.treeminder.dao;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

import java.util.ArrayList;
import java.util.List;



import com.treeminder.model.Register;


public class RegisterDAO {
	
	 // Hash password using SHA-256
    public static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = md.digest(password.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hashedBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error hashing password", e);
        }
    }

    // Register new user
    public static boolean register(String fname, String lname, String username,
            String email, String rawPassword, String role,
            String mobile, String parish, String nursery) {
        
        String hashedPassword = hashPassword(rawPassword);
        
        String sql = "INSERT INTO register (firstname, lastname, username, email, password_hash, role, mobile, parish, nursery, status, created_at) " +
        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'active', NOW())";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, fname);
            ps.setString(2, lname);
            ps.setString(3, username);
            ps.setString(4, email);
            ps.setString(5, hashedPassword); 
            ps.setString(6, role);
            ps.setString(7, mobile);
            ps.setString(8, parish);
            ps.setString(9, nursery);
            
            int result = ps.executeUpdate();
            System.out.println("User registered: " + username + ". Rows affected: " + result);
            return result == 1;

        } catch (SQLException e) {
            System.err.println("Error registering user: " + username);
            e.printStackTrace();  // log properly later
            return false;
        }
    }
    
    // Get user by ID 
    public static Register getUserById(int userId) {
        Register user = null;
        String sql = "SELECT * FROM register WHERE id = ?";
        
        try (Connection c = DBConnection.getConnection();
             PreparedStatement pstmt = c.prepareStatement(sql)) {
            
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                user = new Register();
                user.setId(rs.getInt("id"));
                user.setFirstname(rs.getString("firstname"));
                user.setLastname(rs.getString("lastname"));
                user.setUsername(rs.getString("username"));
                user.setEmail(rs.getString("email"));
                user.setRole(rs.getString("role"));
                user.setMobile(rs.getString("mobile"));
                user.setParish(rs.getString("parish"));
                user.setNursery(rs.getString("nursery"));
                user.setStatus(rs.getString("status"));
                
                Timestamp createdTs = rs.getTimestamp("created_at");
                if (createdTs != null) user.setCreated_at(createdTs.toLocalDateTime());
                
                System.out.println("Retrieved user by ID: " + userId + " - " + user.getUsername());
            }
            
        } catch (Exception e) {
            System.err.println("Error getting user by ID: " + userId);
            e.printStackTrace();
        }
        
        return user;
    }

    public static Register validate(String username, String rawPassword) throws SQLException {
        System.out.println("Validating user in database: " + username);
        
        String hashedPassword = hashPassword(rawPassword);
        
        String sql = "SELECT * FROM register WHERE username = ? AND password_hash = ? AND status = 'active'";
        
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setString(2, hashedPassword);
                
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    System.out.println("User authenticated: " + username);
                

                    // Build Register model from DB row
                    Register r = new Register();
                    r.setId(rs.getInt("id"));
                    r.setFirstname(rs.getString("firstname"));
                    r.setLastname(rs.getString("lastname"));
                    r.setUsername(rs.getString("username"));
                    r.setEmail(rs.getString("email"));
                    r.setRole(rs.getString("role"));
                    r.setMobile(rs.getString("mobile"));
                    r.setParish(rs.getString("parish"));
                    r.setNursery(rs.getString("nursery"));
                    r.setStatus(rs.getString("status")); 


                    Timestamp createdTs = rs.getTimestamp("created_at");
                    if (createdTs != null) r.setCreated_at(createdTs.toLocalDateTime());
                    
                    System.out.println("email "+ rs.getString("email"));
                    
                    System.out.println("Database login successful for user: " + username);
                    return r;
                } else {
                    System.out.println("Invalid credentials for user: " + username);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error validating user: " + username);
            throw e;
        }
        
        return null;
    }

    // List all registered users (for admin) - ADD DEBUG OUTPUT
    public static List<Register> listAll() throws SQLException {
        List<Register> list = new ArrayList<>();
        String sql = "SELECT id, firstname, lastname, username, email, role, mobile, parish, nursery, status, created_at " +
                     "FROM register ORDER BY created_at DESC";
        
        System.out.println("=== DEBUG: Fetching all users from database ===");
        
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
             
            int count = 0;
            while (rs.next()) {
                count++;
                // DEBUG: Print what we're getting from database
                System.out.println("User " + count + " - ID: " + rs.getInt("id") + 
                                 ", Firstname: " + rs.getString("firstname") +
                                 ", Lastname: " + rs.getString("lastname") +
                                 ", Mobile: " + rs.getString("mobile") +
                                 ", Parish: " + rs.getString("parish") +
                                 ", Nursery: " + rs.getString("nursery"));

                Register r = new Register();
                r.setId(rs.getInt("id"));
                r.setFirstname(rs.getString("firstname"));
                r.setLastname(rs.getString("lastname"));
                r.setUsername(rs.getString("username"));
                r.setEmail(rs.getString("email"));
                r.setRole(rs.getString("role"));
                r.setMobile(rs.getString("mobile"));
                r.setParish(rs.getString("parish"));
                r.setNursery(rs.getString("nursery"));
                r.setStatus(rs.getString("status")); // Add this line


                // Set created_at
                Timestamp created = rs.getTimestamp("created_at");
                if (created != null) r.setCreated_at(created.toLocalDateTime());

                list.add(r);
            }
            System.out.println("Retrieved " + count + " users from database");
        } catch (SQLException e) {
            System.err.println("Error fetching users list: " + e.getMessage());
            throw e;
        }
        return list;
    }

    // Remove user
    public static boolean removeUser(int id) throws SQLException {
        String sql = "DELETE FROM register WHERE id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            int result = ps.executeUpdate();
            System.out.println("User removed. ID: " + id + ", Rows affected: " + result);
            return result == 1;
        } catch (SQLException e) {
            System.err.println("Error removing user ID: " + id);
            throw e;
        }
    }

    // Check if username exists
    public static boolean usernameExists(String username) throws SQLException {
        String sql = "SELECT COUNT(*) FROM register WHERE username = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }
        return false;
    }

    // Check if username exists (excluding current user)
    public static boolean usernameExists(String username, int excludeUserId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM register WHERE username = ? AND id != ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setInt(2, excludeUserId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }
        return false;
    }

    // Check if email exists
    public static boolean emailExists(String email) throws SQLException {
        String sql = "SELECT COUNT(*) FROM register WHERE email = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }
        return false;
    }

    // Check if email exists (excluding current user)
    public static boolean emailExists(String email, int excludeUserId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM register WHERE email = ? AND id != ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setInt(2, excludeUserId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }
        return false;
    }

    // Update user profile
		    public static boolean updateUser(int id, String firstname, String lastname, String username, 
		            String email, String password, String role, String mobile, 
		            String parish, String nursery) throws SQLException {
		
		System.out.println("=== Updating user ID: " + id + " ===");
		System.out.println("Firstname: " + firstname);
		System.out.println("Lastname: " + lastname);
		System.out.println("Username: " + username);
		System.out.println("Email: " + email);
		System.out.println("Role: " + role);
		System.out.println("Mobile: " + mobile);
		System.out.println("Parish: " + parish);
		System.out.println("Nursery: " + nursery);
		System.out.println("Password provided: " + (password != null && !password.isEmpty()));
		
		String sql;
		boolean updatePassword = (password != null && !password.trim().isEmpty());
		
		if (updatePassword) {
		// Update with new password
		sql = "UPDATE register SET firstname = ?, lastname = ?, username = ?, email = ?, " +
		"password_hash = ?, role = ?, mobile = ?, parish = ?, nursery = ?, updated_at = NOW() " +
		"WHERE id = ?";
		} else {
		// Update without changing password
		sql = "UPDATE register SET firstname = ?, lastname = ?, username = ?, email = ?, " +
		"role = ?, mobile = ?, parish = ?, nursery = ?, updated_at = NOW() " +
		"WHERE id = ?";
		}
		
		try (Connection c = DBConnection.getConnection();
		PreparedStatement ps = c.prepareStatement(sql)) {
		
		int paramIndex = 1;
		ps.setString(paramIndex++, firstname);
		ps.setString(paramIndex++, lastname);
		ps.setString(paramIndex++, username);
		ps.setString(paramIndex++, email);
		
		if (updatePassword) {
		String hashedPassword = hashPassword(password.trim());
		ps.setString(paramIndex++, hashedPassword);
		System.out.println("Password will be updated for user ID: " + id);
		}
		
		ps.setString(paramIndex++, role);
		ps.setString(paramIndex++, mobile);
		ps.setString(paramIndex++, parish);
		ps.setString(paramIndex++, nursery);
		ps.setInt(paramIndex++, id);
		
		int result = ps.executeUpdate();
		System.out.println("User updated. ID: " + id + ", Rows affected: " + result);
		return result == 1;
		
		} catch (SQLException e) {
		System.err.println("Error updating user ID: " + id);
		e.printStackTrace();
		throw e;
		}
		}

    // Update last login time (for user_activity table)
    public static void updateLastLogin(int userId) throws SQLException {
        String sql = "UPDATE user_activity SET last_login = NOW() WHERE user_id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }
   
    public boolean updateProfilePicture(int userId, String profilePictureUrl) {
        String sql = "UPDATE register SET profile_picture = ? WHERE id = ?";
        
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            
            ps.setString(1, profilePictureUrl);
            ps.setInt(2, userId);
            
            int result = ps.executeUpdate();
            System.out.println("Profile picture updated for user ID: " + userId + ", Rows affected: " + result);
            return result == 1;
            
        } catch (SQLException e) {
            System.err.println("Error updating profile picture for user ID: " + userId);
            e.printStackTrace();
            return false;
        }
    }

    public String getProfilePicture(int userId) {
        String sql = "SELECT profile_picture FROM register WHERE id = ?";
        
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            
            ps.setInt(1, userId);
            
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("profile_picture");
                }
            }
        } catch (SQLException e) {
            System.err.println("Error getting profile picture for user ID: " + userId);
            e.printStackTrace();
        }
        return null;
    }
    
    // Deactivate user (soft delete)
    public static boolean deactivateUser(int id) throws SQLException {
        String sql = "UPDATE register SET status = 'inactive', updated_at = NOW() WHERE id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            int result = ps.executeUpdate();
            System.out.println("User deactivated. ID: " + id + ", Rows affected: " + result);
            return result == 1;
        } catch (SQLException e) {
            System.err.println("Error deactivating user ID: " + id);
            throw e;
        }
    }

    // Activate user
    public static boolean activateUser(int id) throws SQLException {
        String sql = "UPDATE register SET status = 'active', updated_at = NOW() WHERE id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            int result = ps.executeUpdate();
            System.out.println("User activated. ID: " + id + ", Rows affected: " + result);
            return result == 1;
        } catch (SQLException e) {
            System.err.println("Error activating user ID: " + id);
            throw e;
        }
    }
    
 // Update Password method for Forgot Password functionality
    public static boolean updatePassword(String email, String newPassword) throws SQLException {
        System.out.println("=== UPDATE PASSWORD METHOD CALLED ===");
        System.out.println("Email: " + email);
        System.out.println("New Password: " + newPassword);
        
        String hashedPassword = hashPassword(newPassword);
        System.out.println("Hashed Password: " + hashedPassword);
        
        String sql = "UPDATE register SET password_hash = ?, updated_at = NOW() WHERE email = ?";
        System.out.println("SQL: " + sql);
        
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            
            ps.setString(1, hashedPassword);
            ps.setString(2, email);
            
            int result = ps.executeUpdate();
            System.out.println("Password updated for email: " + email + ", Rows affected: " + result);
            
            if (result == 1) {
                System.out.println("SUCCESS: Password updated successfully");
            } else {
                System.out.println("FAILED: No rows affected - email might not exist");
            }
            
            return result == 1;
            
        } catch (SQLException e) {
            System.err.println("ERROR updating password for email: " + email);
            System.err.println("SQL Exception: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    } 
    
}
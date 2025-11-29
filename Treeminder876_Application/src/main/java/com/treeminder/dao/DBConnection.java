package com.treeminder.dao;

import java.io.ByteArrayInputStream;
import java.sql.Connection;
import java.sql.SQLException;

import org.apache.commons.dbcp2.BasicDataSource;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobHttpHeaders;


public class DBConnection {
	 // Azure MySQL connection details
	private static final String DB_URL  = "";
    private static final String DB_USER = "";
    private static final String DB_PASS = "";
    
    // Azure Blob Storage configuration
    private static final String BLOB_CONNECTION_STRING = "";
    private static final String BLOB_CONTAINER_NAME = "";
   
    // Connection pool
    private static BasicDataSource dataSource = null;
    private static BlobContainerClient blobContainerClient = null;

    /**
     * Initialize connection pool
     */
    static {
        initializeDataSource();
    }

    /**
     * Initialize the connection pool with configuration
     */
    private static void initializeDataSource() {
        try {
            dataSource = new BasicDataSource();
            
            // Basic connection settings
            dataSource.setDriverClassName("com.mysql.cj.jdbc.Driver");
            dataSource.setUrl(DB_URL);
            dataSource.setUsername(DB_USER);
            dataSource.setPassword(DB_PASS);
            
            // Connection pool configuration
            dataSource.setInitialSize(3); // Initial number of connections
            dataSource.setMaxTotal(15); // Maximum number of connections
            dataSource.setMaxIdle(8); // Maximum idle connections
            dataSource.setMinIdle(3); // Minimum idle connections
            dataSource.setMaxWaitMillis(30000); // 10 seconds max wait for connection
            
            // Connection validation and testing
            dataSource.setValidationQuery("SELECT 1");
            dataSource.setTestOnBorrow(true);
            dataSource.setTestOnReturn(true);
            dataSource.setTestWhileIdle(true);
            
            // Eviction policy for idle connections
            dataSource.setTimeBetweenEvictionRunsMillis(60000); // Check every 30 seconds
            dataSource.setMinEvictableIdleTimeMillis(300000); // Minimum idle time before eviction (1 minute)
            dataSource.setNumTestsPerEvictionRun(5);
            
            // Connection timeout settings
            //dataSource.setRemoveAbandonedTimeout(300); // 5 minutes
           // dataSource.setRemoveAbandonedOnBorrow(true);
            //dataSource.setRemoveAbandonedOnMaintenance(true);
            
            // **ADD connection properties for Azure MySQL**
            dataSource.setConnectionProperties("useUnicode=true;characterEncoding=utf8;autoReconnect=true;failOverReadOnly=false;maxReconnects=10");
            
            // **VALIDATE connection immediately**
            try (Connection testConn = dataSource.getConnection()) {
                System.out.println("Database connection pool initialized and validated successfully");
            }
            
        } catch (Exception e) {
            System.err.println("Failed to initialize connection pool: " + e.getMessage());
            throw new RuntimeException("Database connection pool initialization failed", e);
        }
    }

    /**
     * Get a connection from the pool
     */
    public static Connection getConnection() throws SQLException {
        if (dataSource == null) {
            initializeDataSource();
        }
        Connection conn = dataSource.getConnection();
        
        // Test connection immediately
        if (conn.isClosed()) {
            throw new SQLException("Received closed connection from pool");
        }
        
        return conn;
    }

    /**
     * Close the connection pool
     */
    public static void closeConnectionPool() {
        if (dataSource != null) {
            try {
                dataSource.close();
                System.out.println("Database connection pool closed successfully");
            } catch (SQLException e) {
                System.err.println("Error closing connection pool: " + e.getMessage());
            }
        }
    }

    /**
     * Get connection pool statistics (useful for monitoring)
     */
    public static void printPoolStatistics() {
        if (dataSource != null) {
            System.out.println("Connection Pool Statistics:");
            System.out.println("Active Connections: " + dataSource.getNumActive());
            System.out.println("Idle Connections: " + dataSource.getNumIdle());
            System.out.println("Max Total Connections: " + dataSource.getMaxTotal());
           // System.out.println("Total Created Connections: " + dataSource.getCreatedCount());
        }
    }

    /**
     * Get Azure Blob Storage container client
     */
    public static BlobContainerClient getBlobContainer() {
        if (blobContainerClient == null) {
            try {
                BlobServiceClient blobServiceClient = new BlobServiceClientBuilder()
                        .connectionString(BLOB_CONNECTION_STRING)
                        .buildClient();
                
                blobContainerClient = blobServiceClient.getBlobContainerClient(BLOB_CONTAINER_NAME);
                
                // Create container if it doesn't exist
                if (!blobContainerClient.exists()) {
                    blobContainerClient.create();
                }
            } catch (Exception e) {
                System.err.println("Failed to initialize Azure Blob Storage: " + e.getMessage());
                e.printStackTrace();
            }
        }
        return blobContainerClient;
    }

    /**
     * Upload plant image to blob storage
     */
    public static String uploadPlantImage(byte[] imageData, int userId, int plantId, String originalFileName) {
        try {
            BlobContainerClient container = getBlobContainer();
            if (container == null) {
                throw new RuntimeException("Blob storage not available");
            }

            // Generate unique blob name
            String extension = getFileExtension(originalFileName);
            String blobName = String.format("plants/user-%d/plant-%d-%d%s", 
                userId, plantId, System.currentTimeMillis(), extension);

            BlobClient blobClient = container.getBlobClient(blobName);
            
            // Set content type based on file extension
            String contentType = getContentType(extension);
            BlobHttpHeaders headers = new BlobHttpHeaders()
                    .setContentType(contentType);

            // Upload image
            blobClient.upload(new ByteArrayInputStream(imageData), imageData.length, true);
            blobClient.setHttpHeaders(headers);

            return blobClient.getBlobUrl();
        } catch (Exception e) {
            System.err.println("Failed to upload image to blob storage: " + e.getMessage());
            throw new RuntimeException("Image upload failed", e);
        }
    }

    /**
     * Upload profile picture to blob storage
     */
    public static String uploadProfilePicture(byte[] imageData, int userId, String originalFileName) {
        try {
            BlobContainerClient container = getBlobContainer();
            if (container == null) {
                throw new RuntimeException("Blob storage not available");
            }

            // Generate unique blob name
            String extension = getFileExtension(originalFileName);
            String blobName = String.format("profiles/user-%d/profile-%d%s", 
                userId, System.currentTimeMillis(), extension);

            BlobClient blobClient = container.getBlobClient(blobName);
            
            String contentType = getContentType(extension);
            BlobHttpHeaders headers = new BlobHttpHeaders()
                    .setContentType(contentType);

            blobClient.upload(new ByteArrayInputStream(imageData), imageData.length, true);
            blobClient.setHttpHeaders(headers);

            return blobClient.getBlobUrl();
        } catch (Exception e) {
            System.err.println("Failed to upload profile picture: " + e.getMessage());
            throw new RuntimeException("Profile picture upload failed", e);
        }
    }

    /**
     * Delete image from blob storage
     */
    public static boolean deleteImage(String imageUrl) {
        try {
            if (imageUrl == null) return true;
            
            BlobContainerClient container = getBlobContainer();
            if (container == null) return false;

            // Extract blob name from URL
            String blobName = extractBlobNameFromUrl(imageUrl);
            if (blobName == null) return false;

            BlobClient blobClient = container.getBlobClient(blobName);
            
            if (blobClient.exists()) {
                blobClient.delete();
                return true;
            }
            return false;
        } catch (Exception e) {
            System.err.println("Failed to delete image: " + e.getMessage());
            return false;
        }
    }

    /**
     * Extract file extension from filename
     */
    private static String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return ".jpg"; // default extension
        }
        return fileName.substring(fileName.lastIndexOf(".")).toLowerCase();
    }

    /**
     * Get content type based on file extension
     */
    private static String getContentType(String extension) {
        switch (extension.toLowerCase()) {
            case ".jpg":
            case ".jpeg":
                return "image/jpeg";
            case ".png":
                return "image/png";
            case ".gif":
                return "image/gif";
            case ".bmp":
                return "image/bmp";
            case ".webp":
                return "image/webp";
            default:
                return "image/jpeg"; // default
        }
    }

    /**
     * Extract blob name from URL
     */
    private static String extractBlobNameFromUrl(String imageUrl) {
        if (imageUrl == null) return null;
        try {
            // URL format: https://account.blob.core.windows.net/container/blob-name
            String[] parts = imageUrl.split("/");
            if (parts.length >= 5) {
                // Join parts after container name
                StringBuilder blobName = new StringBuilder();
                for (int i = 4; i < parts.length; i++) {
                    if (blobName.length() > 0) blobName.append("/");
                    blobName.append(parts[i]);
                }
                return blobName.toString();
            }
        } catch (Exception e) {
            System.err.println("Failed to extract blob name from URL: " + e.getMessage());
        }
        return null;
    }

    // Simple test to confirm connection
    public static void main(String[] args) {
        try (Connection conn = DBConnection.getConnection()) {
            if (conn != null) {
                System.out.println("Connected to Azure MySQL successfully via connection pool!");
                printPoolStatistics();
            } else {
                System.out.println("Failed to connect to Azure MySQL.");
            }
        } catch (SQLException e) {
            System.err.println("Database connection error:");
            e.printStackTrace();
        }
    }
}
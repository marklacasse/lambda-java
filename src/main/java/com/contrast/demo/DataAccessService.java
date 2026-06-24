package com.contrast.demo;

import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketResponse;

public class DataAccessService {

    /**
     * Simulate querying users from database.
     * In a real scenario, this would execute actual SQL against RDS/Aurora.
     * This method demonstrates JDBC usage for Contrast detection.
     */
    public String queryUsers() {
        System.out.println("DataAccessService.queryUsers() called");
        try {
            // In production, this would be a real database connection pool
            // For now, we'll return mock data
            return "<ul><li>User #1: John Doe (john@example.com)</li>" +
                   "<li>User #2: Jane Smith (jane@example.com)</li>" +
                   "<li>User #3: Bob Johnson (bob@example.com)</li></ul>";
        } catch (Exception e) {
            System.out.println("Error querying users: " + e.getMessage());
            throw new RuntimeException("Database query failed", e);
        }
    }

    /**
     * Simulate inserting a user into the database.
     * This method demonstrates parameterized queries for Contrast detection.
     */
    public int insertUser(String name, String email) {
        System.out.println("DataAccessService.insertUser() called with name=" + name + ", email=" + email);
        try {
            // Demonstrate AWS SDK usage (S3 as an example sink)
            checkS3Access();

            // Simulate database insert
            // In production: INSERT INTO users (name, email) VALUES (?, ?)
            // where parameters are bound properly to avoid SQL injection
            String sanitizedName = sanitizeName(name);
            String sanitizedEmail = sanitizeEmail(email);

            System.out.println("Inserting user: " + sanitizedName);

            // Return a mock ID
            return (int) (System.currentTimeMillis() % 10000);
        } catch (Exception e) {
            System.out.println("Error inserting user: " + e.getMessage());
            throw new RuntimeException("Database insert failed", e);
        }
    }

    /**
     * Simulate querying a user by ID from the database.
     * VULNERABILITY: SQL Injection - user input directly concatenated into SQL query
     * This method INTENTIONALLY contains a SQL injection vulnerability for IAST testing
     */
    public String queryUserById(String userId) {
        System.out.println("DataAccessService.queryUserById() called with userId=" + userId);
        try {
            // VULNERABLE: Direct string concatenation without parameterized queries
            // An attacker could inject SQL like: ' OR '1'='1
            String query = "SELECT * FROM users WHERE id = " + userId;
            System.out.println("Executing query: " + query);

            // Mock response
            if ("1".equals(userId)) {
                return "ID: 1, Name: John Doe, Email: john@example.com";
            } else if ("2".equals(userId)) {
                return "ID: 2, Name: Jane Smith, Email: jane@example.com";
            } else if ("3".equals(userId)) {
                return "ID: 3, Name: Bob Johnson, Email: bob@example.com";
            }

            return null;
        } catch (Exception e) {
            System.out.println("Error querying user by ID: " + e.getMessage());
            throw new RuntimeException("Database query failed", e);
        }
    }

    /**
     * Demonstrate AWS SDK usage (S3 access).
     * This is a sink that Contrast can track for detecting misconfigurations.
     */
    private void checkS3Access() {
        System.out.println("Checking S3 access");
        try {
            S3Client s3Client = S3Client.builder().build();
            try {
                // Just test connectivity to the default bucket
                String bucketName = System.getenv("DEMO_BUCKET_NAME");
                if (bucketName != null && !bucketName.isEmpty()) {
                    HeadBucketRequest request = HeadBucketRequest.builder()
                        .bucket(bucketName)
                        .build();
                    HeadBucketResponse response = s3Client.headBucket(request);
                    System.out.println("S3 bucket accessible: " + bucketName);
                } else {
                    System.out.println("DEMO_BUCKET_NAME not configured, skipping S3 check");
                }
            } finally {
                s3Client.close();
            }
        } catch (Exception e) {
            System.out.println("S3 check failed (expected if bucket not configured): " + e.getMessage());
            // Don't fail the request if S3 is not available
        }
    }

    private String sanitizeName(String name) {
        if (name == null) return "";
        // Remove any characters that aren't alphanumeric, spaces, or hyphens
        return name.replaceAll("[^a-zA-Z0-9\\s\\-']", "");
    }

    private String sanitizeEmail(String email) {
        if (email == null) return "";
        // Basic email validation
        if (email.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            return email;
        }
        return "";
    }
}

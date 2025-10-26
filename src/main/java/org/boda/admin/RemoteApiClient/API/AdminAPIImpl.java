// File: RemoteAdminAPIImpl.java
package org.boda.admin.RemoteApiClient.API;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.boda.admin.Data.Model.AdminDataModel;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class AdminAPIImpl implements RemoteAdminAPI {

    private static final String BASE_URL = "http://" + ServerConfig.getServerHost() + ":" + ServerConfig.getServerPort() + "/api/employee";
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public boolean isAdminExists() throws IOException {
        try {
            System.out.println("🔍 Checking admin exists at: " + BASE_URL + "/exists");

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + "/exists"))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("📡 Admin exists response - Status: " + response.statusCode() + ", Body: " + response.body());

            if (response.statusCode() == 200) {
                return Boolean.parseBoolean(response.body().trim());
            } else {
                throw new IOException("Server error: " + response.statusCode() + " - " + response.body());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Request interrupted", e);
        }
    }

    @Override
    public AdminDataModel registerFirstAdmin(AdminDataModel admin) throws IOException {
        try {
            // Use simple String concatenation instead of Jackson serialization
            String json = String.format(
                    "{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"%s\",\"role\":\"%s\",\"serviceType\":\"%s\"}",
                    escapeJson(admin.getName()),
                    escapeJson(admin.getEmail()),
                    escapeJson(admin.getPassword()),
                    "ADMIN",
                    "Administration"
            );

            System.out.println("📤 REGISTRATION REQUEST:");
            System.out.println("URL: " + BASE_URL + "/register");
            System.out.println("JSON: " + json);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + "/register"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            System.out.println("📥 REGISTRATION RESPONSE:");
            System.out.println("Status Code: " + response.statusCode());
            System.out.println("Response Body: " + response.body());

            if (response.statusCode() == 200) {
                try {
                    // Parse the response
                    EmployeeResponse empResponse = mapper.readValue(response.body(), EmployeeResponse.class);
                    AdminDataModel saved = new AdminDataModel();
                    saved.setId(empResponse.getId());
                    saved.setName(empResponse.getName());
                    saved.setEmail(empResponse.getEmail());
                    System.out.println("✅ First admin created: ID " + saved.getId());
                    return saved;
                } catch (JsonProcessingException e) {
                    System.err.println("❌ Failed to parse response: " + e.getMessage());
                    // Even if parsing fails, if status is 200, registration was successful
                    AdminDataModel saved = new AdminDataModel();
                    saved.setName(admin.getName());
                    saved.setEmail(admin.getEmail());
                    System.out.println("✅ Admin registered (response parsing failed but status was 200)");
                    return saved;
                }
            } else {
                String errorMessage = response.body();
                if (errorMessage.contains("Email already exists")) {
                    throw new IOException("Email already exists");
                } else if (errorMessage.contains("Invalid") || response.statusCode() == 400) {
                    throw new IOException("Invalid data: " + errorMessage);
                } else {
                    throw new IOException("Registration failed with status " + response.statusCode() + ": " + errorMessage);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Request interrupted", e);
        } catch (Exception e) {
            System.err.println("❌ Unexpected error during registration: " + e.getMessage());
            throw new IOException("Registration failed: " + e.getMessage(), e);
        }
    }

    @Override
    public AdminDataModel login(String email, String password) throws IOException {
        try {
            System.out.println("🔐 LOGIN ATTEMPT:");
            System.out.println("URL: " + BASE_URL + "/login");
            System.out.println("Email: " + email);

            // SIMPLE FIX: Use string concatenation instead of Jackson
            String jsonRequest = String.format(
                    "{\"email\":\"%s\",\"password\":\"%s\"}",
                    escapeJson(email),
                    escapeJson(password)
            );

            System.out.println("📤 Sending JSON: " + jsonRequest);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + "/login"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonRequest))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            System.out.println("📥 LOGIN RESPONSE:");
            System.out.println("Status Code: " + response.statusCode());
            System.out.println("Response Body: " + response.body());

            if (response.statusCode() == 200) {
                // Use manual JSON parsing to avoid Jackson issues
                return parseAdminFromJson(response.body());
            } else if (response.statusCode() == 401 || response.statusCode() == 400) {
                throw new IOException("Invalid credentials");
            } else {
                throw new IOException("Login failed with status " + response.statusCode() + ": " + response.body());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Request interrupted", e);
        } catch (Exception e) {
            System.err.println("❌ Unexpected login error: " + e.getMessage());
            throw new IOException("Login failed: " + e.getMessage(), e);
        }
    }

    // Helper method for manual JSON parsing
    private AdminDataModel parseAdminFromJson(String json) {
        try {
            AdminDataModel admin = new AdminDataModel();

            // Extract id
            if (json.contains("\"id\":")) {
                int start = json.indexOf("\"id\":") + 5;
                int end = json.indexOf(",", start);
                if (end == -1) end = json.indexOf("}", start);
                String idStr = json.substring(start, end).trim();
                admin.setId(Long.parseLong(idStr));
            }

            // Extract name
            if (json.contains("\"name\":\"")) {
                int start = json.indexOf("\"name\":\"") + 8;
                int end = json.indexOf("\"", start);
                admin.setName(json.substring(start, end));
            }

            // Extract email
            if (json.contains("\"email\":\"")) {
                int start = json.indexOf("\"email\":\"") + 9;
                int end = json.indexOf("\"", start);
                admin.setEmail(json.substring(start, end));
            }

            System.out.println("✅ Parsed admin: " + admin.getName() + " - " + admin.getEmail());
            return admin;

        } catch (Exception e) {
            System.err.println("❌ Manual JSON parsing failed: " + e.getMessage());
            // Fallback: create basic admin
            AdminDataModel admin = new AdminDataModel();
            admin.setName("Admin");
            admin.setEmail("admin@system.com");
            return admin;
        }
    }

    // JSON escaping method
    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
                .replace("/", "\\/");
    }

    // EmployeeResponse class for registration
    private static class EmployeeResponse {
        private Long id;
        private String name;
        private String email;
        private String password;
        private String role;
        private String serviceType;

        // Getters and setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }

        public String getServiceType() { return serviceType; }
        public void setServiceType(String serviceType) { this.serviceType = serviceType; }
    }
}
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

    private static final String BASE_URL = ServerConfig.getServerBaseUrl("admin");
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public boolean isAdminExists() throws IOException {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + "/exists"))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("🔍 Admin existence check: " + response.body());

            if (response.statusCode() == 200) {
                return Boolean.parseBoolean(response.body().trim());
            } else {
                throw new IOException("Server error: " + response.statusCode());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Request interrupted", e);
        }
    }

    @Override
    public AdminDataModel registerFirstAdmin(AdminDataModel admin) throws IOException {
        try {
            String json = mapper.writeValueAsString(admin);
            System.out.println("📤 Registering first admin: " + json);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + "/register-first"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("📥 Admin registration response: " + response.body());

            if (response.statusCode() == 200 || response.statusCode() == 201) {
                AdminDataModel saved = mapper.readValue(response.body(), AdminDataModel.class);
                System.out.println("✅ First admin created: ID " + saved.getId());
                return saved;
            } else {
                throw new IOException("Admin registration failed: " + response.body());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Request interrupted", e);
        } catch (JsonProcessingException e) {
            throw new IOException("Invalid admin data format", e);
        }
    }

    @Override
    public AdminDataModel login(String email, String password) throws IOException {
        try {
            // Create login request object
            LoginRequest loginReq = new LoginRequest(email, password);
            String json = mapper.writeValueAsString(loginReq);
            System.out.println("📤 Admin login request: " + json);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + "/login"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("📥 Login response: " + response.body());

            if (response.statusCode() == 200) {
                AdminDataModel admin = mapper.readValue(response.body(), AdminDataModel.class);
                System.out.println("✅ Admin logged in: " + admin.getEmail());
                return admin;
            } else if (response.statusCode() == 401) {
                throw new IOException("Invalid credentials");
            } else {
                throw new IOException("Login failed: " + response.body());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Request interrupted", e);
        } catch (JsonProcessingException e) {
            throw new IOException("Invalid login data format", e);
        }
    }

    // Helper class for login request
    private static class LoginRequest {
        private String email;
        private String password;

        public LoginRequest(String email, String password) {
            this.email = email;
            this.password = password;
        }

        // Getters (required for Jackson serialization)
        public String getEmail() { return email; }
        public String getPassword() { return password; }
    }
}
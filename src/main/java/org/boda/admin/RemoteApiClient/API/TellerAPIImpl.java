package org.boda.admin.RemoteApiClient.API;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class TellerAPIImpl implements RemoteTellerAPI {

    private static final String BASE_URL = "http://" + ServerConfig.getServerHost() + ":" + ServerConfig.getServerPort() + "/api/employee";
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public boolean addTeller(String name, String email, String password, String serviceType, String role) throws IOException {
        try {
            String json = String.format(
                    "{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"%s\",\"role\":\"%s\",\"serviceType\":\"%s\"}",
                    escapeJson(name),
                    escapeJson(email),
                    escapeJson(password),
                    escapeJson(role),
                    escapeJson(serviceType)
            );

            System.out.println("📤 Adding teller: " + BASE_URL + "/register");
            System.out.println("JSON: " + json);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + "/register"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            System.out.println("📥 Add teller response - Status: " + response.statusCode() + ", Body: " + response.body());

            return response.statusCode() == 200;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Request interrupted", e);
        } catch (Exception e) {
            throw new IOException("Failed to add teller: " + e.getMessage(), e);
        }
    }

    @Override
    public String[] getActiveTellers() throws IOException {
        try {
            System.out.println("📤 Loading active tellers from: " + BASE_URL + "/role/TELLER");

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + "/role/TELLER"))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            System.out.println("📥 Load tellers response - Status: " + response.statusCode());
            System.out.println("📥 Response Body: " + response.body());

            if (response.statusCode() == 200) {
                // Parse the actual JSON response from server
                return parseTellersFromJson(response.body());
            } else {
                throw new IOException("Server returned error: " + response.statusCode() + " - " + response.body());
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Request interrupted", e);
        } catch (Exception e) {
            throw new IOException("Failed to load tellers: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteTeller(String email) throws IOException {
        try {
            // Extract only the email part if it contains the full display string
            String cleanEmail = extractCleanEmail(email);

            // URL encode the email to handle special characters
            String encodedEmail = URLEncoder.encode(cleanEmail, StandardCharsets.UTF_8);
            String deleteUrl = BASE_URL + "/delete/" + encodedEmail;

            System.out.println("📤 Deleting teller: " + deleteUrl);
            System.out.println("📤 Original input: " + email);
            System.out.println("📤 Clean email: " + cleanEmail);
            System.out.println("📤 Encoded email: " + encodedEmail);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(deleteUrl))
                    .timeout(Duration.ofSeconds(10))
                    .DELETE()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            System.out.println("📥 Delete response - Status: " + response.statusCode() + ", Body: " + response.body());

            return response.statusCode() == 200;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Request interrupted", e);
        } catch (Exception e) {
            throw new IOException("Failed to delete teller: " + e.getMessage(), e);
        }
    }

    /**
     * Extract clean email from the display string
     */
    private String extractCleanEmail(String input) {
        if (input == null || input.trim().isEmpty()) {
            return input;
        }

        // If it's just an email, return it directly
        if (input.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            return input;
        }

        // If it's in format "Name - Service Type - email@domain.com"
        // Split by " - " and look for email pattern in the parts
        String[] parts = input.split(" - ");
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
                return trimmed;
            }
        }

        // If no email found, try to extract using regex
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Z|a-z]{2,}\\b");
        java.util.regex.Matcher matcher = pattern.matcher(input);
        if (matcher.find()) {
            return matcher.group();
        }

        // If all else fails, return the original input (will be URL encoded)
        return input;
    }

    /**
     * Parse JSON response from server and convert to String array
     */
    private String[] parseTellersFromJson(String jsonResponse) {
        try {
            List<String> tellers = new ArrayList<>();

            // Parse the JSON array
            JSONArray jsonArray = new JSONArray(jsonResponse);

            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject employee = jsonArray.getJSONObject(i);

                // Extract fields from JSON
                String name = employee.getString("name");
                String email = employee.getString("email");
                String serviceType = employee.optString("serviceType", "Not Specified");
                String role = employee.getString("role");

                // Format the string for display - make email easily extractable
                String tellerInfo = String.format("%s - %s - %s", name, serviceType, email);
                tellers.add(tellerInfo);

                System.out.println("📋 Parsed teller: " + tellerInfo);
            }

            System.out.println("✅ Successfully parsed " + tellers.size() + " tellers from server");
            return tellers.toArray(new String[0]);

        } catch (Exception e) {
            System.err.println("❌ Error parsing JSON response: " + e.getMessage());
            System.err.println("❌ Raw JSON: " + jsonResponse);

            // Fallback to empty array if parsing fails
            return new String[0];
        }
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
                .replace("/", "\\/");
    }
}
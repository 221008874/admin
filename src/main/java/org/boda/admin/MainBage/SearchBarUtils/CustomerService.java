package org.boda.admin.MainBage.SearchBarUtils;

import org.boda.admin.Data.Model.AdminFeedback;
import org.boda.admin.Data.Model.Customer;
import org.boda.admin.RemoteApiClient.API.ServerConfig;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class CustomerService {
    public static class TicketReportResponse {
        public TicketReportDto data;
        public String message;
        public boolean success;
    }

    public static class TicketReportDto {
        public java.time.LocalDate date;
        public int totalTickets;
        public int activeCount;
        public int completedCount;
        public int cancelledCount;
        public List<HourlyDataDto> hourlyData;

        // Inner class for hourly data
        public static class HourlyDataDto {
            public int hour;
            public int count;
        }
    }

    private static final String BASE_URL = "http://" + ServerConfig.getServerHost() + ":" + ServerConfig.getServerPort() + "/api/users";
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    /**
     * Search customers by name, phone, email, or customer number
     */

    // **** ADD THIS HELPER METHOD FOR SAFE INTEGER PARSING ****
    private int safeParseInt(String json, String key) {
        try {
            int start = json.indexOf(key);
            if (start == -1) return 0; // Key not found
            start += key.length();
            // Skip any whitespace or colon
            while (start < json.length() && (json.charAt(start) == ' ' || json.charAt(start) == ':')) {
                start++;
            }
            int end = start;
            // Find the end of the number (comma, brace, etc.)
            while (end < json.length() && Character.isDigit(json.charAt(end))) {
                end++;
            }
            if (end == start) return 0; // No digits found
            String numberStr = json.substring(start, end);
            return Integer.parseInt(numberStr);
        } catch (Exception e) {
            System.err.println("Error parsing int for key '" + key + "': " + e.getMessage());
            return 0;
        }
    }

    // **** ADD THIS HELPER METHOD FOR PARSING NUMBERS FROM PART STRINGS (e.g., "hour":5) ****
    private int safeParseIntFromPart(String part, String key) {
        try {
            int start = part.indexOf(key);
            if (start == -1) return 0;
            start += key.length();
            // Skip any whitespace or colon
            while (start < part.length() && (part.charAt(start) == ' ' || part.charAt(start) == ':')) {
                start++;
            }
            int end = start;
            while (end < part.length() && Character.isDigit(part.charAt(end))) {
                end++;
            }
            if (end == start) return 0;
            String numberStr = part.substring(start, end);
            return Integer.parseInt(numberStr);
        } catch (Exception e) {
            System.err.println("Error parsing int from part '" + part + "' for key '" + key + "': " + e.getMessage());
            return 0;
        }
    }

    public List<Customer> searchCustomers(String query) throws IOException {
        try {
            System.out.println("🔍 Searching customers: " + query);

            String url = BASE_URL + "/search?q=" + java.net.URLEncoder.encode(query, "UTF-8");

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            System.out.println("📥 Customer search response: " + response.statusCode() + " - " + response.body());

            if (response.statusCode() == 200) {
                return parseCustomersFromJson(response.body());
            } else {
                throw new IOException("Search failed: " + response.statusCode());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Request interrupted", e);
        } catch (Exception e) {
            System.err.println("❌ Customer search error: " + e.getMessage());
            throw new IOException("Search failed: " + e.getMessage(), e);
        }
    }

    /**
     * Get all customers
     */
    public List<Customer> getAllCustomers() throws IOException {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                return parseCustomersFromJson(response.body());
            } else {
                throw new IOException("Failed to fetch customers: " + response.statusCode());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Request interrupted", e);
        } catch (Exception e) {
            System.err.println("❌ Get all customers error: " + e.getMessage());
            throw new IOException("Failed to load customers: " + e.getMessage(), e);
        }
    }

    private List<Customer> parseCustomersFromJson(String json) {
        List<Customer> customers = new ArrayList<>();

        try {
            if (json == null || json.trim().isEmpty() || json.equals("[]")) {
                return customers;
            }
            debugJsonResponse(json);

            // Manual JSON parsing for userDataModel array
            String content = json.substring(1, json.length() - 1);
            String[] userObjects = content.split("\\},\\{");

            for (String userStr : userObjects) {
                Customer customer = parseCustomerFromString(userStr);
                if (customer != null) {
                    customers.add(customer);
                }
            }

            System.out.println("✅ Parsed " + customers.size() + " customers");
            return customers;

        } catch (Exception e) {
            System.err.println("❌ Failed to parse customers JSON: " + e.getMessage());
            return customers;
        }
    }

    // Updated parseCustomerFromString method in CustomerService.java
    private Customer parseCustomerFromString(String userStr) {
        try {
            Customer customer = new Customer();

            // Extract id
            if (userStr.contains("\"id\":")) {
                int start = userStr.indexOf("\"id\":") + 5;
                int end = userStr.indexOf(",", start);
                if (end == -1) end = userStr.indexOf("}", start);
                String idStr = userStr.substring(start, end).trim();
                customer.setId(Long.parseLong(idStr));
            }

            // Extract name
            if (userStr.contains("\"name\":\"")) {
                int start = userStr.indexOf("\"name\":\"") + 8;
                int end = userStr.indexOf("\"", start);
                customer.setName(userStr.substring(start, end));
            }

            // Extract phone (phoneNumber in your model)
            if (userStr.contains("\"phoneNumber\":\"")) {
                int start = userStr.indexOf("\"phoneNumber\":\"") + 15;
                int end = userStr.indexOf("\"", start);
                customer.setPhone(userStr.substring(start, end));
            }

            // Extract email
            if (userStr.contains("\"email\":\"")) {
                int start = userStr.indexOf("\"email\":\"") + 9;
                int end = userStr.indexOf("\"", start);
                customer.setEmail(userStr.substring(start, end));
            }

            // Extract customerNumber
            if (userStr.contains("\"customerNumber\":")) {
                int start = userStr.indexOf("\"customerNumber\":") + 17;
                int end = userStr.indexOf(",", start);
                if (end == -1) end = userStr.indexOf("}", start);
                String custNumStr = userStr.substring(start, end).trim();
                if (!custNumStr.equals("null") && !custNumStr.isEmpty()) {
                    customer.setCustomerNumber(custNumStr);
                }
            }

            // Extract serviceType
            if (userStr.contains("\"serviceType\":\"")) {
                int start = userStr.indexOf("\"serviceType\":\"") + 15;
                int end = userStr.indexOf("\"", start);
                customer.setServiceType(userStr.substring(start, end));
            }

            // Extract ticketStatus
            if (userStr.contains("\"ticketStatus\":\"")) {
                int start = userStr.indexOf("\"ticketStatus\":\"") + 16;
                int end = userStr.indexOf("\"", start);
                customer.setTicketStatus(userStr.substring(start, end));
            }

            // Extract createdAt (maps to ticketGenerationTime)
            boolean hasCreatedAt = false;
            if (userStr.contains("\"createdAt\":\"")) {
                int start = userStr.indexOf("\"createdAt\":\"") + 13;
                int end = userStr.indexOf("\"", start);
                String timeStr = userStr.substring(start, end);
                try {
                    LocalDateTime time = parseDateTime(timeStr);
                    if (time != null) {
                        customer.setCreatedAt(time);
                        hasCreatedAt = true;
                    }
                } catch (Exception e) {
                    System.err.println("❌ Failed to parse created at time: " + timeStr);
                }
            }

            // If no createdAt, use current time as fallback for reporting
            if (!hasCreatedAt) {
                customer.setCreatedAt(LocalDateTime.now());
                System.out.println("⚠️  No createdAt found for customer, using current time as fallback");
            }

            // Extract serviceCompletedAt
            if (userStr.contains("\"serviceCompletedAt\":\"")) {
                int start = userStr.indexOf("\"serviceCompletedAt\":\"") + 23;
                int end = userStr.indexOf("\"", start);
                String timeStr = userStr.substring(start, end);
                if (!timeStr.equals("null") && !timeStr.isEmpty()) {
                    try {
                        LocalDateTime time = parseDateTime(timeStr);
                        customer.setServiceCompletedAt(time);
                    } catch (Exception e) {
                        System.err.println("❌ Failed to parse service completed at time: " + timeStr);
                    }
                }
            }

            // Extract serviceCancelledAt
            if (userStr.contains("\"serviceCancelledAt\":\"")) {
                int start = userStr.indexOf("\"serviceCancelledAt\":\"") + 23;
                int end = userStr.indexOf("\"", start);
                String timeStr = userStr.substring(start, end);
                if (!timeStr.equals("null") && !timeStr.isEmpty()) {
                    try {
                        LocalDateTime time = parseDateTime(timeStr);
                        customer.setServiceCancelledAt(time);
                    } catch (Exception e) {
                        System.err.println("❌ Failed to parse service cancelled at time: " + timeStr);
                    }
                }
            }

            return customer;

        } catch (Exception e) {
            System.err.println("❌ Failed to parse user string: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }


    private LocalDateTime parseDateTime(String timeStr) {
        if (timeStr == null || timeStr.isEmpty()) {
            return null;
        }

        // Fix invalid year format (025 -> 2025)
        if (timeStr.startsWith("025-")) {
            timeStr = "2025" + timeStr.substring(3);
        }

        // Try different formats
        String[] formats = {
                "yyyy-MM-dd'T'HH:mm:ss.SSSSSS",
                "yyyy-MM-dd'T'HH:mm:ss.SSSSS",
                "yyyy-MM-dd'T'HH:mm:ss.SSSS",
                "yyyy-MM-dd'T'HH:mm:ss.SSS",
                "yyyy-MM-dd'T'HH:mm:ss.S",
                "yyyy-MM-dd'T'HH:mm:ss"
        };

        for (String format : formats) {
            try {
                java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern(format);
                return LocalDateTime.parse(timeStr, formatter);
            } catch (Exception e) {
                // Try next format
            }
        }

        // If all formats fail, try to extract basic components
        try {
            // Handle malformed dates like "025-11-18T11:35:01.09674"
            if (timeStr.contains("T") && timeStr.contains(".")) {
                String[] parts = timeStr.split("T");
                String datePart = parts[0];
                String timePart = parts[1];

                // Fix year if needed
                if (datePart.startsWith("025-")) {
                    datePart = "2025" + datePart.substring(3);
                }

                // Take only first 3 digits after decimal for milliseconds
                String[] timeAndMs = timePart.split("\\.");
                String timeWithoutMs = timeAndMs[0];
                String ms = timeAndMs.length > 1 ? timeAndMs[1].substring(0, Math.min(3, timeAndMs[1].length())) : "000";

                String fullTime = datePart + "T" + timeWithoutMs + "." + ms;
                return LocalDateTime.parse(fullTime);
            }
        } catch (Exception e2) {
            // If all attempts fail, return null
        }

        return null;
    }


    // Add this method to CustomerService.java
    private void debugJsonResponse(String json) {
        System.out.println("🔍 RAW JSON RESPONSE:");
        System.out.println(json);
        System.out.println("🔍 END RAW JSON");
    }

    public TicketReportDto generateTicketReport(LocalDate date, String reportType) throws IOException, InterruptedException {
        System.out.println("🔍 Generating ticket report for date: " + date + ", type: " + reportType);

        String url = BASE_URL + "/admin/reports/tickets?date=" + date + "&statusFilter=" + reportType;
        System.out.println("📤 Request URL: " + url);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        System.out.println("📥 Report response: " + response.statusCode() + " - " + response.body());

        if (response.statusCode() == 200) {
            String jsonResponse = response.body();
            TicketReportDto report = new TicketReportDto();
            report.date = date;

            // **** USE A HELPER METHOD FOR SAFE PARSING ****
            report.totalTickets = safeParseInt(jsonResponse, "\"totalTickets\":");
            report.activeCount = safeParseInt(jsonResponse, "\"activeCount\":");
            report.completedCount = safeParseInt(jsonResponse, "\"completedCount\":");
            report.cancelledCount = safeParseInt(jsonResponse, "\"cancelledCount\":");

            // Extract hourlyData (simplified)
            report.hourlyData = new ArrayList<>();
            int hourlyStart = jsonResponse.indexOf("\"hourlyData\":[");
            if (hourlyStart != -1) {
                int hourlyEnd = jsonResponse.indexOf("]", hourlyStart);
                String hourlyArray = jsonResponse.substring(hourlyStart + 14, hourlyEnd);
                if (!hourlyArray.trim().isEmpty()) {
                    String[] entries = hourlyArray.split("\\},\\{");
                    for (String entry : entries) {
                        entry = entry.replace("{", "").replace("}", "");
                        String[] parts = entry.split(",");
                        int hour = 0, count = 0;
                        for (String part : parts) {
                            if (part.contains("\"hour\":")) {
                                hour = safeParseIntFromPart(part, "\"hour\":");
                            } else if (part.contains("\"count\":")) {
                                count = safeParseIntFromPart(part, "\"count\":");
                            }
                        }
                        TicketReportDto.HourlyDataDto data = new TicketReportDto.HourlyDataDto();
                        data.hour = hour;
                        data.count = count;
                        report.hourlyData.add(data);
                    }
                }
            }

            System.out.println("✅ Parsed report with " + report.totalTickets + " tickets");
            return report;
        } else {
            throw new IOException("Report generation failed: " + response.statusCode());
        }
    }

    public List<AdminFeedback> getAllFeedbackForAdmin() throws IOException, InterruptedException {
        String url = BASE_URL + "/admin/feedback/all";
        System.out.println("📤 Fetching feedback from: " + url);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        System.out.println("📥 Feedback response: " + response.statusCode());
        System.out.println("Response body preview: " +
                (response.body() != null ? response.body().substring(0, Math.min(200, response.body().length())) : "null"));

        if (response.statusCode() == 200) {
            return parseFeedbackListFromJson(response.body());
        } else if (response.statusCode() == 403) {
            throw new IOException("Access forbidden - Admin privileges required");
        } else {
            throw new IOException("Failed to fetch feedback: " + response.statusCode());
        }
    }
    private List<AdminFeedback> parseFeedbackListFromJson(String json) {
        List<AdminFeedback> feedbackList = new ArrayList<>();

        if (json == null || json.trim().isEmpty() || json.equals("[]")) {
            return feedbackList;
        }

        try {
            // Remove outer brackets and split by objects
            String content = json.substring(1, json.length() - 1);
            String[] feedbackObjects = content.split("\\},\\{");

            for (String feedbackStr : feedbackObjects) {
                AdminFeedback feedback = parseFeedbackFromString(feedbackStr);
                if (feedback != null) {
                    feedbackList.add(feedback);
                }
            }

            System.out.println("✅ Parsed " + feedbackList.size() + " feedback entries");
        } catch (Exception e) {
            System.err.println("❌ Failed to parse feedback JSON: " + e.getMessage());
            e.printStackTrace();
        }

        return feedbackList;
    }

    private AdminFeedback parseFeedbackFromString(String feedbackStr) {
        debugFeedbackJson(feedbackStr);
        try {
            AdminFeedback feedback = new AdminFeedback();

            // Clean up the string
            feedbackStr = feedbackStr.replace("{", "").replace("}", "");

            // Split into key-value pairs
            String[] pairs = feedbackStr.split(",");

            for (String pair : pairs) {
                String[] kv = pair.split(":", 2);
                if (kv.length < 2) continue;

                String key = kv[0].trim().replace("\"", "");
                String value = kv[1].trim();

                // Remove quotes from string values
                if (value.startsWith("\"") && value.endsWith("\"")) {
                    value = value.substring(1, value.length() - 1);
                }

                switch (key) {
                    case "id":
                        if (!value.equals("null")) {
                            feedback.setId(Long.parseLong(value));
                        }
                        break;
                    case "email":
                        feedback.setEmail(value);
                        break;
                    case "serviceType":
                        feedback.setServiceType(value);
                        break;
                    case "rating":
                        if (!value.equals("null") && !value.isEmpty()) {
                            feedback.setRating(Integer.parseInt(value));
                        }
                        break;
                    case "feedback":
                        feedback.setFeedback(value);
                        break;
                    case "submittedAt":
                        if (!value.equals("null")) {
                            // Parse the date string
                            try {
                                // Handle different date formats
                                value = value.replace("T", " ");
                                String[] dateTimeParts = value.split(" ");
                                if (dateTimeParts.length >= 1) {
                                    String datePart = dateTimeParts[0];
                                    String timePart = dateTimeParts.length > 1 ? dateTimeParts[1] : "00:00:00";

                                    // Fix year if needed
                                    if (datePart.startsWith("025-")) {
                                        datePart = "2025" + datePart.substring(3);
                                    }

                                    // Parse date and time
                                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss[.SSS]");
                                    LocalDateTime dateTime = LocalDateTime.parse(datePart + " " + timePart.split("\\.")[0], formatter);
                                    feedback.setSubmittedAt(dateTime);
                                }
                            } catch (Exception e) {
                                System.err.println("❌ Failed to parse date: " + value);
                            }
                        }
                        break;
                }
            }

            return feedback;

        } catch (Exception e) {
            System.err.println("❌ Failed to parse feedback string: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }



    // Add this method to CustomerService for debugging
    private void debugFeedbackJson(String json) {
        System.out.println("=== FEEDBACK JSON DEBUG ===");
        System.out.println("JSON Length: " + json.length());
        System.out.println("First 500 chars: " +
                (json.length() > 500 ? json.substring(0, 500) + "..." : json));
        System.out.println("=== END DEBUG ===");
    }

}
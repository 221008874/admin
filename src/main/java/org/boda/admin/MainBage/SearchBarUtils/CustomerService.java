package org.boda.admin.MainBage.SearchBarUtils;

import org.boda.admin.Data.Model.Customer;
import org.boda.admin.RemoteApiClient.API.ServerConfig;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class CustomerService {

    private static final String BASE_URL = "http://" + ServerConfig.getServerHost() + ":" + ServerConfig.getServerPort() + "/api/users";
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    /**
     * Search customers by name, phone, email, or customer number
     */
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
                if (!custNumStr.equals("null")) {
                    customer.setCustomerNumber(Integer.parseInt(custNumStr));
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

            return customer;

        } catch (Exception e) {
            System.err.println("❌ Failed to parse user string: " + e.getMessage());
            return null;
        }
    }
}
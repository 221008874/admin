package org.boda.admin.MainBage.SearchBarUtils;

import org.boda.admin.Data.Model.Customer;
import org.boda.admin.MainBage.SearchBarUtils.CustomerService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class CustomerCache {

    private static final List<Customer> customers = new CopyOnWriteArrayList<>();
    private static final CustomerService customerService = new CustomerService();
    private static boolean isLoaded = false;

    /**
     * Load all customers from server (once at startup)
     */
    public static synchronized void loadAll() {
        try {
            List<Customer> fetched = customerService.getAllCustomers();
            customers.clear();
            customers.addAll(fetched);
            isLoaded = true;
            System.out.println("✅ CustomerCache: Loaded " + customers.size() + " customers");
        } catch (Exception e) {
            System.err.println("❌ CustomerCache: Failed to load from server: " + e.getMessage());
            isLoaded = false;
        }
    }

    /**
     * Get all customers (for search)
     */
    public static List<Customer> getAll() {
        return new ArrayList<>(customers); // Return copy
    }

    /**
     * Search by name, phone, or email
     */
    public static List<Customer> search(String query) {
        if (!isLoaded || query == null || query.trim().isEmpty()) {
            return new ArrayList<>();
        }

        String q = query.toLowerCase().trim();
        return customers.stream()
                .filter(c -> c.getName().toLowerCase().contains(q) ||
                        c.getPhone().toLowerCase().contains(q) ||
                        c.getEmail().toLowerCase().contains(q))
                .toList();
    }

    /**
     * Add or update a customer
     */
    public static void upsert(Customer customer) {
        customers.removeIf(c -> c.getId().equals(customer.getId()));
        customers.add(customer);
    }

    /**
     * Remove a customer
     */
    public static void remove(Long customerId) {
        customers.removeIf(c -> c.getId().equals(customerId));
    }

    /**
     * Reload from server (manual refresh)
     */
    public static void refresh() {
        loadAll();
    }

    public static boolean isLoaded() {
        return isLoaded;
    }
}
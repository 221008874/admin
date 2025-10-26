package org.boda.admin.MainBage.SearchBarUtils;

import org.boda.admin.Data.Model.Customer;

/**
 * Global context to hold currently selected customer
 */
public class CustomerContext {

    private static Customer selectedCustomer;

    public static void setSelectedCustomer(Customer customer) {
        selectedCustomer = customer;
    }

    public static Customer getSelectedCustomer() {
        return selectedCustomer;
    }

    public static void clear() {
        selectedCustomer = null;
    }
}
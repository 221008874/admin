package org.boda.admin.MainBage.SearchBarUtils;

import javafx.scene.control.ListCell;
import org.boda.admin.Data.Model.Customer;

public class CustomerListCell extends ListCell<Customer> {

    @Override
    protected void updateItem(Customer customer, boolean empty) {
        super.updateItem(customer, empty);

        if (empty || customer == null) {
            setText(null);
            setGraphic(null);
        } else {
            // Create a nice display format
            StringBuilder display = new StringBuilder();
            display.append("👤 ").append(customer.getName());

            if (customer.getCustomerNumber() != null) {
                display.append(" | #").append(customer.getCustomerNumber());
            }

            display.append(" | 📞 ").append(customer.getPhone());
            display.append(" | 📧 ").append(customer.getEmail());

            // Add status with color coding
            if (customer.getTicketStatus() != null) {
                switch (customer.getTicketStatus().toUpperCase()) {
                    case "ACTIVE" -> display.append(" | 🟢 ACTIVE");
                    case "INACTIVE" -> display.append(" | ⚪ INACTIVE");
                    case "CANCELLED" -> display.append(" | 🔴 CANCELLED");
                    default -> display.append(" | ").append(customer.getTicketStatus());
                }
            }

            setText(display.toString());
        }
    }
}
// File: org.boda.admin.Data.Model.Customer.java
package org.boda.admin.Data.Model;

import java.time.LocalDateTime;

public class Customer {
    private Long id;
    private String name;
    private String phone;
    private String email;
    private String customerNumber;
    private String serviceType;
    private String ticketStatus;

    // Add timestamp fields that map to server model
    private LocalDateTime createdAt;      // Maps to server's createdAt
    private LocalDateTime serviceCompletedAt; // Maps to server's serviceCompletedAt
    private LocalDateTime serviceCancelledAt; // Maps to server's serviceCancelledAt
    private LocalDateTime ticketGenerationTime; // For consistency (same as createdAt)
    private LocalDateTime arrivalTime;
    private LocalDateTime serviceStartTime;
    private LocalDateTime serviceEndTime;

    // Existing getters and setters...
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getCustomerNumber() { return customerNumber; }
    public void setCustomerNumber(String customerNumber) { this.customerNumber = customerNumber; }

    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }

    public String getTicketStatus() { return ticketStatus; }
    public void setTicketStatus(String ticketStatus) { this.ticketStatus = ticketStatus; }

    // Timestamp getters and setters
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getServiceCompletedAt() { return serviceCompletedAt; }
    public void setServiceCompletedAt(LocalDateTime serviceCompletedAt) { this.serviceCompletedAt = serviceCompletedAt; }

    public LocalDateTime getServiceCancelledAt() { return serviceCancelledAt; }
    public void setServiceCancelledAt(LocalDateTime serviceCancelledAt) { this.serviceCancelledAt = serviceCancelledAt; }

    public LocalDateTime getTicketGenerationTime() {
        // Use createdAt as the ticket generation time if not set separately
        return ticketGenerationTime != null ? ticketGenerationTime : createdAt;
    }
    public void setTicketGenerationTime(LocalDateTime ticketGenerationTime) { this.ticketGenerationTime = ticketGenerationTime; }

    public LocalDateTime getArrivalTime() { return arrivalTime; }
    public void setArrivalTime(LocalDateTime arrivalTime) { this.arrivalTime = arrivalTime; }

    public LocalDateTime getServiceStartTime() { return serviceStartTime; }
    public void setServiceStartTime(LocalDateTime serviceStartTime) { this.serviceStartTime = serviceStartTime; }

    public LocalDateTime getServiceEndTime() { return serviceEndTime; }
    public void setServiceEndTime(LocalDateTime serviceEndTime) { this.serviceEndTime = serviceEndTime; }
}
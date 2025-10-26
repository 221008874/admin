package org.boda.admin.Data.Model;

public class Customer {
    private Long id;
    private String name;
    private String phone;
    private String email;
    private String serviceType;
    private Integer customerNumber;
    private String ticketStatus;

    public Customer() {}

    public Customer(Long id, String name, String phone, String email, String serviceType,
                    Integer customerNumber, String ticketStatus) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.serviceType = serviceType;
        this.customerNumber = customerNumber;
        this.ticketStatus = ticketStatus;
    }

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }

    public Integer getCustomerNumber() { return customerNumber; }
    public void setCustomerNumber(Integer customerNumber) { this.customerNumber = customerNumber; }

    public String getTicketStatus() { return ticketStatus; }
    public void setTicketStatus(String ticketStatus) { this.ticketStatus = ticketStatus; }
}
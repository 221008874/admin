package org.boda.admin.Data.Model;

// Supporting classes
public class PeakHourData {
    private int hour; // 0-23
    private int customerCount;

    public PeakHourData(int hour, int customerCount) {
        this.hour = hour;
        this.customerCount = customerCount;
    }

    // Getters and setters...
    public int getHour() {
        return hour;
    }

    public void setHour(int hour) {
        this.hour = hour;
    }

    public int getCustomerCount() {
        return customerCount;
    }

    public void setCustomerCount(int customerCount) {
        this.customerCount = customerCount;
    }
}

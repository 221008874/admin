// File: org.boda.admin.Data.Model.DailyReport.java
package org.boda.admin.Data.Model;

import java.time.LocalDate;
import java.util.List;

public class DailyReport {
    private LocalDate date;
    private int totalCustomers;
    private int activeCustomers;
    private int completedCustomers;
    private List<PeakHourData> peakHours; // Hourly breakdown
    private List<ServiceTypeCount> serviceTypeBreakdown;
    private double averageWaitTimeMinutes;

    // Constructor, getters, and setters
    public DailyReport(LocalDate date) {
        this.date = date;
    }

    // Getters and setters...
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public int getTotalCustomers() { return totalCustomers; }
    public void setTotalCustomers(int totalCustomers) { this.totalCustomers = totalCustomers; }

    public int getActiveCustomers() { return activeCustomers; }
    public void setActiveCustomers(int activeCustomers) { this.activeCustomers = activeCustomers; }

    public int getCompletedCustomers() { return completedCustomers; }
    public void setCompletedCustomers(int completedCustomers) { this.completedCustomers = completedCustomers; }

    public List<PeakHourData> getPeakHours() { return peakHours; }
    public void setPeakHours(List<PeakHourData> peakHours) { this.peakHours = peakHours; }

    public List<ServiceTypeCount> getServiceTypeBreakdown() { return serviceTypeBreakdown; }
    public void setServiceTypeBreakdown(List<ServiceTypeCount> serviceTypeBreakdown) {
        this.serviceTypeBreakdown = serviceTypeBreakdown;
    }

    public double getAverageWaitTimeMinutes() { return averageWaitTimeMinutes; }
    public void setAverageWaitTimeMinutes(double averageWaitTimeMinutes) {
        this.averageWaitTimeMinutes = averageWaitTimeMinutes;
    }
}


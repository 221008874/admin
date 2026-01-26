// File: org.boda.admin.Data.Model.TicketReport.java
package org.boda.admin.Data.Model;

import java.time.LocalDate;
import java.util.List;

public class TicketReport {
    private LocalDate date;
    private int totalTickets;
    private int activeCount;
    private int completedCount;
    private int cancelledCount;
    private List<HourlyTicketData> hourlyData;
    private String reportType; // "ALL", "ACTIVE", "COMPLETED", "CANCELLED", "ACTIVE_COMPLETED"

    public TicketReport(LocalDate date) {
        this.date = date;
    }

    // Getters & Setters
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public int getTotalTickets() { return totalTickets; }
    public void setTotalTickets(int totalTickets) { this.totalTickets = totalTickets; }

    public int getActiveCount() { return activeCount; }
    public void setActiveCount(int activeCount) { this.activeCount = activeCount; }

    public int getCompletedCount() { return completedCount; }
    public void setCompletedCount(int completedCount) { this.completedCount = completedCount; }

    public int getCancelledCount() { return cancelledCount; }
    public void setCancelledCount(int cancelledCount) { this.cancelledCount = cancelledCount; }

    public List<HourlyTicketData> getHourlyData() { return hourlyData; }
    public void setHourlyData(List<HourlyTicketData> hourlyData) { this.hourlyData = hourlyData; }

    public String getReportType() { return reportType; }
    public void setReportType(String reportType) { this.reportType = reportType; }
}


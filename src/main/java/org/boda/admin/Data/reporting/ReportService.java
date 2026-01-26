// File: org.boda.admin.Reporting.ReportService.java
package org.boda.admin.Data.reporting;

import org.boda.admin.Data.Model.Customer;
import org.boda.admin.Data.Model.TicketReport;
import org.boda.admin.Data.Model.HourlyTicketData;
import org.boda.admin.MainBage.SearchBarUtils.CustomerService;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class ReportService {
    private final CustomerService customerService = new CustomerService();

    public TicketReport generateTicketReport(LocalDate date, String reportType) throws IOException, InterruptedException {
        // Call the new, efficient endpoint on the Local Server
        CustomerService.TicketReportDto serverReport = customerService.generateTicketReport(date, reportType);

        // Convert the server DTO to the JavaFX app's model
        TicketReport report = new TicketReport(date);
        report.setReportType(reportType);
        report.setTotalTickets(serverReport.totalTickets);
        report.setActiveCount(serverReport.activeCount);
        report.setCompletedCount(serverReport.completedCount);
        report.setCancelledCount(serverReport.cancelledCount);

        // Convert hourly data
        List<org.boda.admin.Data.Model.HourlyTicketData> hourlyData = new ArrayList<>();
        for (CustomerService.TicketReportDto.HourlyDataDto serverData : serverReport.hourlyData) {
            hourlyData.add(new org.boda.admin.Data.Model.HourlyTicketData(serverData.hour, serverData.count));
        }
        report.setHourlyData(hourlyData);

        return report;
    }

    private List<Customer> filterByDate(List<Customer> customers, LocalDate date) {
        if (date == null) return customers;

        System.out.println("🔍 Filtering customers for date: " + date);

        List<Customer> filtered = customers.stream()
                .filter(customer -> {
                    LocalDateTime createdAt = customer.getCreatedAt();
                    if (createdAt != null) {
                        boolean matches = createdAt.toLocalDate().equals(date);
                        System.out.println("Customer ID " + customer.getId() + " createdAt: " + createdAt + " matches " + date + ": " + matches);
                        return matches;
                    }
                    // If no timestamp, include in report (fallback)
                    System.out.println("Customer ID " + customer.getId() + " has no createdAt, including as fallback");
                    return true;
                })
                .collect(Collectors.toList());

        System.out.println("✅ Filtered " + filtered.size() + " customers for date " + date);
        return filtered;
    }

    private List<Customer> filterByStatus(List<Customer> customers, String reportType) {
        switch (reportType) {
            case "ACTIVE":
                return customers.stream()
                        .filter(c -> "ACTIVE".equalsIgnoreCase(c.getTicketStatus()))
                        .collect(Collectors.toList());
            case "COMPLETED":
                return customers.stream()
                        .filter(c -> "COMPLETED".equalsIgnoreCase(c.getTicketStatus()))
                        .collect(Collectors.toList());
            case "CANCELLED":
                return customers.stream()
                        .filter(c -> "CANCELLED".equalsIgnoreCase(c.getTicketStatus()))
                        .collect(Collectors.toList());
            case "ACTIVE_COMPLETED":
                return customers.stream()
                        .filter(c -> "ACTIVE".equalsIgnoreCase(c.getTicketStatus()) ||
                                "COMPLETED".equalsIgnoreCase(c.getTicketStatus()))
                        .collect(Collectors.toList());
            case "ALL":
            default:
                return new ArrayList<>(customers);
        }
    }

    // File: org.boda.admin.Reporting.ReportService.java
    private List<HourlyTicketData> generateHourlyData(List<Customer> tickets) {
        // Initialize all 24 hours with 0 count
        Map<Integer, Integer> hourlyMap = new HashMap<>();
        for (int i = 0; i < 24; i++) {
            hourlyMap.put(i, 0);
        }

        int validTickets = 0;
        int invalidTickets = 0;

        // Count tickets per hour based on actual creation time (ticket generation time)
        for (Customer ticket : tickets) {
            int hour = -1; // Invalid hour

            if (ticket.getCreatedAt() != null) {
                hour = ticket.getCreatedAt().getHour();
                validTickets++;
            } else {
                // Fallback to current hour if no timestamp
                hour = java.time.LocalTime.now().getHour();
                invalidTickets++;
            }

            // Ensure hour is valid (0-23)
            if (hour >= 0 && hour < 24) {
                hourlyMap.put(hour, hourlyMap.get(hour) + 1);
            } else {
                System.err.println("❌ Invalid hour: " + hour + " for ticket: " + ticket.getId());
            }
        }

        System.out.println("✅ Processed " + validTickets + " valid tickets, " + invalidTickets + " without timestamps");

        return hourlyMap.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new HourlyTicketData(entry.getKey(), entry.getValue()))
                .filter(data -> data.getCount() > 0) // Only include hours with data
                .collect(Collectors.toList());
    }
}
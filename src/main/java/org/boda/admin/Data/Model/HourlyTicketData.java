package org.boda.admin.Data.Model;

// Hourly data for chart
public class HourlyTicketData {
    private int hour;
    private int count;

    public HourlyTicketData(int hour, int count) {
        this.hour = hour;
        this.count = count;
    }

    public int getHour() { return hour; }
    public int getCount() { return count; }
}

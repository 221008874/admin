package org.boda.admin.Data.Model;

public class ServiceTypeCount {
    private String serviceType;
    private int count;

    public ServiceTypeCount(String serviceType, int count) {
        this.serviceType = serviceType;
        this.count = count;
    }

    // Getters and setters...
    public String getServiceType() {
        return serviceType;
    }

    public void setServiceType(String serviceType) {
        this.serviceType = serviceType;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }
}

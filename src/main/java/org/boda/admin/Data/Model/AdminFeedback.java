// File: org/boda/admin/Data/Model/AdminFeedback.java (RENAME/CREATE THIS)
package org.boda.admin.Data.Model;

import java.time.LocalDateTime;

public class AdminFeedback {
    private Long id;
    private String email;
    private String serviceType;
    private Integer rating;
    private String feedback;
    private LocalDateTime submittedAt;

    // Constructors
    public AdminFeedback() {}

    public AdminFeedback(Long id, String email, String serviceType,
                         Integer rating, String feedback, LocalDateTime submittedAt) {
        this.id = id;
        this.email = email;
        this.serviceType = serviceType;
        this.rating = rating;
        this.feedback = feedback;
        this.submittedAt = submittedAt;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }

    public Integer getRating() { return rating; }
    public void setRating(Integer rating) { this.rating = rating; }

    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
}
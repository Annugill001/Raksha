package com.raksha.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "sos_alerts", indexes = {
    @Index(name = "idx_sos_user", columnList = "user_id"),
    @Index(name = "idx_sos_status", columnList = "status"),
    @Index(name = "idx_sos_created", columnList = "createdAt")
})
public class SosAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false, unique = true, length = 32)
    private String alertCode;

    @Column(nullable = false, length = 24)
    private String severity = "CRITICAL"; // CRITICAL, HIGH, MEDICAL, FOLLOWING

    @Column(nullable = false, length = 24)
    private String triggerType = "MANUAL_SOS"; // MANUAL_SOS, MISSED_CHECKIN, SILENT, QUICK_CALL

    @Column(nullable = false, length = 24)
    private String status = "ACTIVE"; // ACTIVE, RESPONDING, RESOLVED, FALSE_ALARM

    private Double latitude;
    private Double longitude;

    @Column(length = 300)
    private String addressSnapshot;

    @Column(length = 500)
    private String message;

    private Integer batteryLevel;

    @Column(nullable = false)
    private Integer contactsNotified = 0;

    @Column(nullable = false)
    private boolean emailDispatched = false;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime resolvedAt;

    @Column(length = 400)
    private String resolutionNote;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getAlertCode() { return alertCode; }
    public void setAlertCode(String alertCode) { this.alertCode = alertCode; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getTriggerType() { return triggerType; }
    public void setTriggerType(String triggerType) { this.triggerType = triggerType; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public String getAddressSnapshot() { return addressSnapshot; }
    public void setAddressSnapshot(String addressSnapshot) { this.addressSnapshot = addressSnapshot; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public Integer getBatteryLevel() { return batteryLevel; }
    public void setBatteryLevel(Integer batteryLevel) { this.batteryLevel = batteryLevel; }
    public Integer getContactsNotified() { return contactsNotified; }
    public void setContactsNotified(Integer contactsNotified) { this.contactsNotified = contactsNotified; }
    public boolean isEmailDispatched() { return emailDispatched; }
    public void setEmailDispatched(boolean emailDispatched) { this.emailDispatched = emailDispatched; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
    public String getResolutionNote() { return resolutionNote; }
    public void setResolutionNote(String resolutionNote) { this.resolutionNote = resolutionNote; }
}

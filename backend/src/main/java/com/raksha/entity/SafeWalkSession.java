package com.raksha.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "safe_walk_sessions", indexes = {
    @Index(name = "idx_safewalk_user", columnList = "user_id"),
    @Index(name = "idx_safewalk_status", columnList = "status")
})
public class SafeWalkSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(length = 200)
    private String startLocation;

    @Column(length = 200)
    private String destination;

    private Double startLat;
    private Double startLng;
    private Double destLat;
    private Double destLng;

    @Column(nullable = false)
    private Integer expectedMinutes = 20;

    @Column(nullable = false)
    private LocalDateTime checkInDeadline;

    @Column(nullable = false, length = 24)
    private String status = "ACTIVE"; // ACTIVE, CHECKED_IN, OVERDUE_ALERTED, CANCELLED

    @Column(nullable = false)
    private boolean guardianNotified = false;

    @Column(nullable = false, updatable = false)
    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    @Column(length = 200)
    private String notes;

    @PrePersist
    protected void onCreate() {
        if (startedAt == null) startedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getStartLocation() { return startLocation; }
    public void setStartLocation(String startLocation) { this.startLocation = startLocation; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public Double getStartLat() { return startLat; }
    public void setStartLat(Double startLat) { this.startLat = startLat; }
    public Double getStartLng() { return startLng; }
    public void setStartLng(Double startLng) { this.startLng = startLng; }
    public Double getDestLat() { return destLat; }
    public void setDestLat(Double destLat) { this.destLat = destLat; }
    public Double getDestLng() { return destLng; }
    public void setDestLng(Double destLng) { this.destLng = destLng; }
    public Integer getExpectedMinutes() { return expectedMinutes; }
    public void setExpectedMinutes(Integer expectedMinutes) { this.expectedMinutes = expectedMinutes; }
    public LocalDateTime getCheckInDeadline() { return checkInDeadline; }
    public void setCheckInDeadline(LocalDateTime checkInDeadline) { this.checkInDeadline = checkInDeadline; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isGuardianNotified() { return guardianNotified; }
    public void setGuardianNotified(boolean guardianNotified) { this.guardianNotified = guardianNotified; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}

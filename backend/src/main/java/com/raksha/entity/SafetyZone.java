package com.raksha.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "safety_zones", indexes = {
    @Index(name = "idx_zones_city", columnList = "city"),
    @Index(name = "idx_zones_risk", columnList = "riskLevel")
})
public class SafetyZone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 140)
    private String name;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(length = 40)
    private String areaType = "COMMERCIAL"; // TRANSIT, MARKET, CAMPUS, RESIDENTIAL, HIGHWAY, COMMERCIAL

    @Column(nullable = false)
    private Double centerLat;

    @Column(nullable = false)
    private Double centerLng;

    @Column(nullable = false)
    private Integer radiusMeters = 900;

    @Column(nullable = false)
    private Integer safetyScore = 80;

    @Column(nullable = false, length = 20)
    private String riskLevel = "MODERATE"; // SAFE, MODERATE, CAUTION, HIGH_RISK

    @Column(length = 30)
    private String lightingRating = "Good"; // Excellent, Good, Dim, Poor

    @Column(length = 30)
    private String patrolFrequency = "Moderate"; // High, Moderate, Low

    @Column(nullable = false)
    private Integer reportCount = 0;

    @Column(length = 400)
    private String notes;

    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void touch() {
        updatedAt = LocalDateTime.now();
        if (safetyScore >= 82) riskLevel = "SAFE";
        else if (safetyScore >= 68) riskLevel = "MODERATE";
        else if (safetyScore >= 52) riskLevel = "CAUTION";
        else riskLevel = "HIGH_RISK";
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getAreaType() { return areaType; }
    public void setAreaType(String areaType) { this.areaType = areaType; }
    public Double getCenterLat() { return centerLat; }
    public void setCenterLat(Double centerLat) { this.centerLat = centerLat; }
    public Double getCenterLng() { return centerLng; }
    public void setCenterLng(Double centerLng) { this.centerLng = centerLng; }
    public Integer getRadiusMeters() { return radiusMeters; }
    public void setRadiusMeters(Integer radiusMeters) { this.radiusMeters = radiusMeters; }
    public Integer getSafetyScore() { return safetyScore; }
    public void setSafetyScore(Integer safetyScore) { this.safetyScore = safetyScore; }
    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
    public String getLightingRating() { return lightingRating; }
    public void setLightingRating(String lightingRating) { this.lightingRating = lightingRating; }
    public String getPatrolFrequency() { return patrolFrequency; }
    public void setPatrolFrequency(String patrolFrequency) { this.patrolFrequency = patrolFrequency; }
    public Integer getReportCount() { return reportCount; }
    public void setReportCount(Integer reportCount) { this.reportCount = reportCount; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

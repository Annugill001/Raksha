package com.raksha.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "emergency_places", indexes = {
    @Index(name = "idx_places_type", columnList = "type"),
    @Index(name = "idx_places_city", columnList = "city")
})
public class EmergencyPlace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, length = 32)
    private String type; // POLICE_STATION, HOSPITAL, WOMEN_DESK, FIRE_STATION, PHARMACY_24X7, SHELTER

    @Column(nullable = false, length = 80)
    private String city;

    @Column(length = 80)
    private String state;

    @Column(length = 300)
    private String address;

    @Column(length = 40)
    private String phone;

    @Column(length = 40)
    private String alternatePhone;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(nullable = false)
    private boolean open24x7 = true;

    @Column(nullable = false)
    private boolean hasWomenHelpdesk = false;

    @Column(nullable = false)
    private boolean verified = true;

    private Double rating = 4.4;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAlternatePhone() { return alternatePhone; }
    public void setAlternatePhone(String alternatePhone) { this.alternatePhone = alternatePhone; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public boolean isOpen24x7() { return open24x7; }
    public void setOpen24x7(boolean open24x7) { this.open24x7 = open24x7; }
    public boolean isHasWomenHelpdesk() { return hasWomenHelpdesk; }
    public void setHasWomenHelpdesk(boolean hasWomenHelpdesk) { this.hasWomenHelpdesk = hasWomenHelpdesk; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }
}

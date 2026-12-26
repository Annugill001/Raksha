package com.raksha.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "helplines", indexes = {
    @Index(name = "idx_helplines_category", columnList = "category")
})
public class Helpline {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String number;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, length = 30)
    private String category; // NATIONAL, WOMEN, POLICE, MEDICAL, CHILD, CYBER, MENTAL_HEALTH, SENIOR, DISASTER, RAILWAY

    @Column(length = 280)
    private String description;

    @Column(length = 80)
    private String stateScope = "All India";

    @Column(nullable = false)
    private boolean available24x7 = true;

    @Column(nullable = false)
    private Integer priorityOrder = 10;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNumber() { return number; }
    public void setNumber(String number) { this.number = number; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getStateScope() { return stateScope; }
    public void setStateScope(String stateScope) { this.stateScope = stateScope; }
    public boolean isAvailable24x7() { return available24x7; }
    public void setAvailable24x7(boolean available24x7) { this.available24x7 = available24x7; }
    public Integer getPriorityOrder() { return priorityOrder; }
    public void setPriorityOrder(Integer priorityOrder) { this.priorityOrder = priorityOrder; }
}

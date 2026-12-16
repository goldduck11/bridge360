package com.bridge360.relocation.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "relocation_items",
        uniqueConstraints = @UniqueConstraint(name = "uk_relocation_item", columnNames = {"application_id", "item_name"}))
public class RelocationItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false)
    private long applicationId;

    @Column(name = "item_name", nullable = false, length = 255)
    private String itemName;

    @Column(nullable = false)
    private boolean completed;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    protected RelocationItem() {}

    public RelocationItem(long applicationId, String itemName, boolean completed, LocalDateTime completedAt) {
        this.applicationId = applicationId;
        this.itemName = itemName;
        this.completed = completed;
        this.completedAt = completedAt;
    }

    public Long getId() { return id; }
    public long getApplicationId() { return applicationId; }
    public String getItemName() { return itemName; }
    public boolean isCompleted() { return completed; }
    public LocalDateTime getCompletedAt() { return completedAt; }
}


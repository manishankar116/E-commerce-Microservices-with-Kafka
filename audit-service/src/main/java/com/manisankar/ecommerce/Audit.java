package com.manisankar.ecommerce;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.util.Date;
import java.util.UUID;

@Entity
public class Audit {

    @Id
    public UUID id;

    public String eventType;

    public Date createdAt;

    public String actionFrom;

    public Audit(UUID id, String eventType, Date createdAt, String actionFrom) {
        this.id = id;
        this.eventType = eventType;
        this.createdAt = createdAt;
        this.actionFrom = actionFrom;
    }

    public Audit() {
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public String getActionFrom() {
        return actionFrom;
    }

    public void setActionFrom(String actionFrom) {
        this.actionFrom = actionFrom;
    }
}

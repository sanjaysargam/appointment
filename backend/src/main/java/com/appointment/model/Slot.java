package com.appointment.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Slot {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private User provider;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private boolean booked;
    /** Optimistic lock: two concurrent bookings of the same slot cannot both succeed. */
    @Version
    private Long version;

    public Long getId() { return id; }
    public User getProvider() { return provider; }
    public void setProvider(User provider) { this.provider = provider; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public boolean isBooked() { return booked; }
    public void setBooked(boolean booked) { this.booked = booked; }
}

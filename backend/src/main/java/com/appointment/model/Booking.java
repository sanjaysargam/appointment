package com.appointment.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Booking {
    public enum Status { BOOKED, CANCELLED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Slot slot;
    @ManyToOne(optional = false)
    private User customer;
    @Enumerated(EnumType.STRING)
    private Status status = Status.BOOKED;
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public Slot getSlot() { return slot; }
    public void setSlot(Slot slot) { this.slot = slot; }
    public User getCustomer() { return customer; }
    public void setCustomer(User customer) { this.customer = customer; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}

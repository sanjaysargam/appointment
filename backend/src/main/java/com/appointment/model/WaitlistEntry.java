package com.appointment.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"slot_id", "customer_id"}))
public class WaitlistEntry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Slot slot;
    @ManyToOne(optional = false)
    private User customer;
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public Slot getSlot() { return slot; }
    public void setSlot(Slot slot) { this.slot = slot; }
    public User getCustomer() { return customer; }
    public void setCustomer(User customer) { this.customer = customer; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}

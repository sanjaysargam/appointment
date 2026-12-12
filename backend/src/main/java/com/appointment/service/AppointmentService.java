package com.appointment.service;

import com.appointment.model.*;
import com.appointment.repo.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AppointmentService {
    private final UserRepository users;
    private final SlotRepository slots;
    private final BookingRepository bookings;
    private final WaitlistRepository waitlist;

    public AppointmentService(UserRepository users, SlotRepository slots,
                              BookingRepository bookings, WaitlistRepository waitlist) {
        this.users = users; this.slots = slots; this.bookings = bookings; this.waitlist = waitlist;
    }

    public User user(String email) {
        return users.findByEmail(email).orElseThrow(() -> err(HttpStatus.UNAUTHORIZED, "Unknown user"));
    }

    @Transactional
    public Slot createSlot(String email, LocalDateTime start, LocalDateTime end) {
        User provider = user(email);
        if (start == null || end == null || !end.isAfter(start)) throw err(HttpStatus.BAD_REQUEST, "End must be after start");
        if (start.isBefore(LocalDateTime.now())) throw err(HttpStatus.BAD_REQUEST, "Slot must be in the future");
        if (slots.overlaps(provider.getId(), start, end)) throw err(HttpStatus.CONFLICT, "Overlaps an existing slot");
        Slot s = new Slot();
        s.setProvider(provider); s.setStartTime(start); s.setEndTime(end);
        return slots.save(s);
    }

    @Transactional
    public void deleteSlot(String email, Long slotId) {
        Slot s = slot(slotId);
        if (!s.getProvider().getId().equals(user(email).getId())) throw err(HttpStatus.FORBIDDEN, "Not your slot");
        if (s.isBooked()) throw err(HttpStatus.CONFLICT, "Slot is booked; ask customer to cancel first");
        waitlist.deleteAll(waitlist.findBySlotIdOrderByCreatedAt(slotId));
        slots.delete(s);
    }

    @Transactional
    public Booking book(String email, Long slotId) {
        User customer = user(email);
        Slot s = slot(slotId);
        if (s.isBooked()) throw err(HttpStatus.CONFLICT, "Slot already booked - join the waiting list instead");
        if (s.getStartTime().isBefore(LocalDateTime.now())) throw err(HttpStatus.BAD_REQUEST, "Slot is in the past");
        if (bookings.customerClash(customer.getId(), s.getStartTime(), s.getEndTime()))
            throw err(HttpStatus.CONFLICT, "You already have a booking at that time");
        return assign(s, customer);
    }

    @Transactional
    public WaitlistEntry joinWaitlist(String email, Long slotId) {
        User customer = user(email);
        Slot s = slot(slotId);
        if (!s.isBooked()) throw err(HttpStatus.BAD_REQUEST, "Slot is free - book it directly");
        if (waitlist.existsBySlotIdAndCustomerId(slotId, customer.getId())) throw err(HttpStatus.CONFLICT, "Already on waiting list");
        boolean holdsIt = bookings.findByCustomerIdOrderBySlotStartTime(customer.getId()).stream()
                .anyMatch(b -> b.getStatus() == Booking.Status.BOOKED && b.getSlot().getId().equals(slotId));
        if (holdsIt) throw err(HttpStatus.CONFLICT, "You already hold this slot");
        WaitlistEntry w = new WaitlistEntry();
        w.setSlot(s); w.setCustomer(customer);
        return waitlist.save(w);
    }

    @Transactional
    public void leaveWaitlist(String email, Long entryId) {
        WaitlistEntry w = waitlist.findById(entryId).orElseThrow(() -> err(HttpStatus.NOT_FOUND, "Not found"));
        if (!w.getCustomer().getId().equals(user(email).getId())) throw err(HttpStatus.FORBIDDEN, "Not yours");
        waitlist.delete(w);
    }

    /** Cancel by customer or the slot's provider. Slot goes to first eligible waitlisted customer. */
    @Transactional
    public Booking cancel(String email, Long bookingId) {
        User u = user(email);
        Booking b = bookings.findById(bookingId).orElseThrow(() -> err(HttpStatus.NOT_FOUND, "Booking not found"));
        Slot s = b.getSlot();
        boolean allowed = b.getCustomer().getId().equals(u.getId()) || s.getProvider().getId().equals(u.getId());
        if (!allowed) throw err(HttpStatus.FORBIDDEN, "Not allowed");
        if (b.getStatus() == Booking.Status.CANCELLED) throw err(HttpStatus.CONFLICT, "Already cancelled");
        b.setStatus(Booking.Status.CANCELLED);
        s.setBooked(false);
        bookings.saveAndFlush(b);
        slots.saveAndFlush(s);
        promoteFromWaitlist(s);
        return b;
    }

    private void promoteFromWaitlist(Slot s) {
        for (WaitlistEntry w : waitlist.findBySlotIdOrderByCreatedAt(s.getId())) {
            waitlist.delete(w);
            if (!bookings.customerClash(w.getCustomer().getId(), s.getStartTime(), s.getEndTime())) {
                assign(s, w.getCustomer());
                return;
            }
        }
    }

    private Booking assign(Slot s, User customer) {
        s.setBooked(true);
        slots.saveAndFlush(s); // @Version check rejects a concurrent double booking
        Booking b = new Booking();
        b.setSlot(s); b.setCustomer(customer);
        return bookings.save(b);
    }

    public List<Slot> upcomingSlots() { return slots.findByStartTimeAfterOrderByStartTime(LocalDateTime.now()); }
    public List<Slot> providerSlots(String email) { return slots.findByProviderIdOrderByStartTime(user(email).getId()); }
    public long waitlistCount(Long slotId) { return waitlist.countBySlotId(slotId); }

    public List<Booking> myBookings(String email) {
        User u = user(email);
        return u.getRole() == User.Role.PROVIDER
                ? bookings.findBySlotProviderIdOrderBySlotStartTime(u.getId())
                : bookings.findByCustomerIdOrderBySlotStartTime(u.getId());
    }

    public List<WaitlistEntry> myWaitlist(String email) { return waitlist.findByCustomerId(user(email).getId()); }

    private Slot slot(Long id) { return slots.findById(id).orElseThrow(() -> err(HttpStatus.NOT_FOUND, "Slot not found")); }

    private static ResponseStatusException err(HttpStatus status, String msg) { return new ResponseStatusException(status, msg); }
}

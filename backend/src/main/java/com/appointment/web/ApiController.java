package com.appointment.web;

import com.appointment.model.*;
import com.appointment.service.AppointmentService;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {
    public record SlotReq(LocalDateTime startTime, LocalDateTime endTime) {}
    public record SlotView(Slot slot, long waitlist) {}

    private final AppointmentService svc;

    public ApiController(AppointmentService svc) { this.svc = svc; }

    @GetMapping("/me")
    public User me(Principal p) { return svc.user(p.getName()); }

    @GetMapping("/slots")
    public List<SlotView> slots() { return svc.upcomingSlots().stream().map(this::view).toList(); }

    @GetMapping("/slots/mine")
    public List<SlotView> mySlots(Principal p) { return svc.providerSlots(p.getName()).stream().map(this::view).toList(); }

    @PostMapping("/slots")
    public Slot create(@RequestBody SlotReq r, Principal p) { return svc.createSlot(p.getName(), r.startTime(), r.endTime()); }

    @DeleteMapping("/slots/{id}")
    public void delete(@PathVariable Long id, Principal p) { svc.deleteSlot(p.getName(), id); }

    @PostMapping("/slots/{id}/book")
    public Booking book(@PathVariable Long id, Principal p) { return svc.book(p.getName(), id); }

    @PostMapping("/slots/{id}/waitlist")
    public WaitlistEntry join(@PathVariable Long id, Principal p) { return svc.joinWaitlist(p.getName(), id); }

    @DeleteMapping("/waitlist/{id}")
    public void leave(@PathVariable Long id, Principal p) { svc.leaveWaitlist(p.getName(), id); }

    @GetMapping("/waitlist")
    public List<WaitlistEntry> myWaitlist(Principal p) { return svc.myWaitlist(p.getName()); }

    @GetMapping("/bookings")
    public List<Booking> bookings(Principal p) { return svc.myBookings(p.getName()); }

    @PostMapping("/bookings/{id}/cancel")
    public Booking cancel(@PathVariable Long id, Principal p) { return svc.cancel(p.getName(), id); }

    private SlotView view(Slot s) { return new SlotView(s, svc.waitlistCount(s.getId())); }
}

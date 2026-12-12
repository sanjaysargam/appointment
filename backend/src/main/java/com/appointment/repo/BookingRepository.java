package com.appointment.repo;

import com.appointment.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByCustomerIdOrderBySlotStartTime(Long customerId);
    List<Booking> findBySlotProviderIdOrderBySlotStartTime(Long providerId);

    /** Customer may not hold two active bookings that overlap in time. */
    @Query("select count(b) > 0 from Booking b where b.customer.id = :customerId and b.status = 'BOOKED' " +
           "and b.slot.startTime < :end and b.slot.endTime > :start")
    boolean customerClash(Long customerId, LocalDateTime start, LocalDateTime end);
}

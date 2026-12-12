package com.appointment.repo;

import com.appointment.model.Slot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDateTime;
import java.util.List;

public interface SlotRepository extends JpaRepository<Slot, Long> {
    List<Slot> findByProviderIdOrderByStartTime(Long providerId);
    List<Slot> findByStartTimeAfterOrderByStartTime(LocalDateTime time);

    @Query("select count(s) > 0 from Slot s where s.provider.id = :providerId and s.startTime < :end and s.endTime > :start")
    boolean overlaps(Long providerId, LocalDateTime start, LocalDateTime end);
}

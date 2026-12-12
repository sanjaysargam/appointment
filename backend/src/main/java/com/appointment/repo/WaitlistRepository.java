package com.appointment.repo;

import com.appointment.model.WaitlistEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface WaitlistRepository extends JpaRepository<WaitlistEntry, Long> {
    List<WaitlistEntry> findBySlotIdOrderByCreatedAt(Long slotId);
    List<WaitlistEntry> findByCustomerId(Long customerId);
    boolean existsBySlotIdAndCustomerId(Long slotId, Long customerId);
    long countBySlotId(Long slotId);
}

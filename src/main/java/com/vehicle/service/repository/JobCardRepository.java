package com.vehicle.service.repository;

import com.vehicle.service.domain.JobCard;
import com.vehicle.service.domain.JobCardStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.Optional;

public interface JobCardRepository extends JpaRepository<JobCard, Long> {
    boolean existsByBooking_BookingId(Long bookingId);
    Optional<JobCard> findByBooking_BookingId(Long bookingId);
    boolean existsByTechnician_TechnicianId(Long technicianId);
    boolean existsByTechnician_TechnicianIdAndJobCardIdNotAndJobStatusIn(
            Long technicianId, Long jobCardId, Collection<JobCardStatus> statuses);
}

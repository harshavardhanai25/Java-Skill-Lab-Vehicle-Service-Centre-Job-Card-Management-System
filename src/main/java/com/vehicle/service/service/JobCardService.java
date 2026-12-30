package com.vehicle.service.service;

import com.vehicle.service.api.dto.Requests.JobCardRequest;
import com.vehicle.service.domain.*;
import com.vehicle.service.exception.BusinessRuleException;
import com.vehicle.service.exception.ResourceNotFoundException;
import com.vehicle.service.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class JobCardService {
    private static final List<JobCardStatus> ACTIVE_JOB_STATUSES =
            List.of(JobCardStatus.OPEN, JobCardStatus.IN_PROGRESS, JobCardStatus.ON_HOLD);

    private final JobCardRepository jobCards;
    private final BookingRepository bookings;
    private final TechnicianRepository technicians;

    public JobCardService(JobCardRepository jobCards, BookingRepository bookings, TechnicianRepository technicians) {
        this.jobCards = jobCards;
        this.bookings = bookings;
        this.technicians = technicians;
    }

    @Transactional(readOnly = true)
    public List<JobCard> findAll() { return jobCards.findAll(); }

    @Transactional(readOnly = true)
    public JobCard findById(Long id) {
        return jobCards.findById(id).orElseThrow(() -> new ResourceNotFoundException("Job card not found: " + id));
    }

    public JobCard create(JobCardRequest request) {
        if (jobCards.existsByBooking_BookingId(request.bookingId())) {
            throw new BusinessRuleException("A job card already exists for this booking");
        }
        ServiceBooking booking = bookings.findById(request.bookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Service booking not found: " + request.bookingId()));
        if (booking.getBookingStatus() == BookingStatus.CANCELLED
                || booking.getBookingStatus() == BookingStatus.COMPLETED
                || booking.getBookingStatus() == BookingStatus.DELIVERED) {
            throw new BusinessRuleException("Cannot create a job card for a " + booking.getBookingStatus() + " booking");
        }
        validateDates(request);
        Technician technician = technicians.findById(request.technicianId())
                .orElseThrow(() -> new ResourceNotFoundException("Technician not found: " + request.technicianId()));
        if (technician.getAvailabilityStatus() == AvailabilityStatus.ON_LEAVE) {
            throw new BusinessRuleException("Selected technician is on leave");
        }

        JobCardStatus initialStatus = request.jobStatus() == null ? JobCardStatus.OPEN : request.jobStatus();
        if (initialStatus != JobCardStatus.OPEN && initialStatus != JobCardStatus.IN_PROGRESS) {
            throw new BusinessRuleException("New job card must start as OPEN or IN_PROGRESS");
        }

        JobCard card = new JobCard();
        card.setBooking(booking);
        card.setTechnician(technician);
        card.setOpenedDate(request.openedDate());
        card.setPromisedDate(request.promisedDate());
        card.setLabourEstimate(request.labourEstimate());
        card.setJobStatus(initialStatus);
        card.setCompletionNotes(normalizeBlank(request.completionNotes()));
        booking.setBookingStatus(BookingStatus.IN_PROGRESS);
        technician.setAvailabilityStatus(AvailabilityStatus.BUSY);
        return jobCards.save(card);
    }

    public JobCard update(Long id, JobCardRequest request) {
        JobCard card = findById(id);
        if (card.getJobStatus() == JobCardStatus.DELIVERED
                || card.getJobStatus() == JobCardStatus.CANCELLED) {
            throw new BusinessRuleException("Delivered or cancelled job card cannot be edited");
        }
        validateDates(request);
        Technician previousTechnician = card.getTechnician();
        Technician technician = technicians.findById(request.technicianId())
                .orElseThrow(() -> new ResourceNotFoundException("Technician not found: " + request.technicianId()));
        boolean technicianChanged = previousTechnician == null
                || !previousTechnician.getTechnicianId().equals(technician.getTechnicianId());
        if (technicianChanged && technician.getAvailabilityStatus() == AvailabilityStatus.ON_LEAVE) {
            throw new BusinessRuleException("Selected technician is on leave");
        }

        card.setTechnician(technician);
        card.setOpenedDate(request.openedDate());
        card.setPromisedDate(request.promisedDate());
        card.setLabourEstimate(request.labourEstimate());
        card.setCompletionNotes(normalizeBlank(request.completionNotes()));

        boolean isActive = ACTIVE_JOB_STATUSES.contains(card.getJobStatus());
        if (technicianChanged) {
            if (previousTechnician != null) {
                releaseTechnicianIfIdle(previousTechnician, card.getJobCardId());
            }
            if (isActive && technician.getAvailabilityStatus() != AvailabilityStatus.ON_LEAVE) {
                technician.setAvailabilityStatus(AvailabilityStatus.BUSY);
            }
        } else if (!isActive) {
            releaseTechnicianIfIdle(technician, card.getJobCardId());
            card.getBooking().setBookingStatus(BookingStatus.valueOf(card.getJobStatus().name()));
        }
        return jobCards.save(card);
    }

    public void delete(Long id) {
        throw new BusinessRuleException("Job cards cannot be deleted");
    }

    public JobCard updateStatus(Long id, String status) {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Job card status is required");
        }
        JobCardStatus next;
        try {
            next = JobCardStatus.valueOf(status.trim().toUpperCase().replace(' ', '_'));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid job card status: " + status);
        }
        JobCard card = findById(id);
        JobCardStatus current = card.getJobStatus();
        if (current == next) {
            return card;
        }
        if (current == JobCardStatus.DELIVERED || current == JobCardStatus.CANCELLED) {
            throw new BusinessRuleException("Terminal job card status cannot be changed");
        }
        if (next == JobCardStatus.DELIVERED && current != JobCardStatus.COMPLETED) {
            throw new BusinessRuleException("Job card must be COMPLETED before delivery");
        }
        if (next == JobCardStatus.COMPLETED && current != JobCardStatus.IN_PROGRESS && current != JobCardStatus.ON_HOLD) {
            throw new BusinessRuleException("Job card must be IN_PROGRESS or ON_HOLD before completion");
        }
        if (next == JobCardStatus.IN_PROGRESS && current != JobCardStatus.OPEN && current != JobCardStatus.ON_HOLD) {
            throw new BusinessRuleException("Job card can enter IN_PROGRESS only from OPEN or ON_HOLD");
        }
        card.setJobStatus(next);
        card.getBooking().setBookingStatus(BookingStatus.valueOf(next.name()));
        Technician technician = card.getTechnician();
        if (technician != null) {
            if (next == JobCardStatus.COMPLETED || next == JobCardStatus.DELIVERED || next == JobCardStatus.CANCELLED) {
                releaseTechnicianIfIdle(technician, card.getJobCardId());
            } else if (technician.getAvailabilityStatus() != AvailabilityStatus.ON_LEAVE) {
                technician.setAvailabilityStatus(AvailabilityStatus.BUSY);
            }
        }
        return jobCards.save(card);
    }

    private void validateDates(JobCardRequest request) {
        if (request.promisedDate() != null && request.promisedDate().isBefore(request.openedDate())) {
            throw new BusinessRuleException("Promised date cannot be before opened date");
        }
    }

    private void releaseTechnicianIfIdle(Technician technician, Long excludeJobCardId) {
        if (technician == null || technician.getAvailabilityStatus() == AvailabilityStatus.ON_LEAVE) {
            return;
        }
        boolean hasOtherActive = jobCards.existsByTechnician_TechnicianIdAndJobCardIdNotAndJobStatusIn(
                technician.getTechnicianId(), excludeJobCardId, ACTIVE_JOB_STATUSES);
        if (!hasOtherActive) {
            technician.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
        }
    }

    private String normalizeBlank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

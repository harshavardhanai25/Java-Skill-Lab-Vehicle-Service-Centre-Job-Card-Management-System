package com.vehicle.service.service;

import com.vehicle.service.api.dto.Requests.BookingRequest;
import com.vehicle.service.domain.*;
import com.vehicle.service.exception.BusinessRuleException;
import com.vehicle.service.exception.DuplicateResourceException;
import com.vehicle.service.exception.ResourceNotFoundException;
import com.vehicle.service.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class BookingService {
    private static final List<JobCardStatus> ACTIVE_JOB_STATUSES =
            List.of(JobCardStatus.OPEN, JobCardStatus.IN_PROGRESS, JobCardStatus.ON_HOLD);
    private static final List<BookingStatus> ACTIVE_BOOKING_STATUSES =
            List.of(BookingStatus.OPEN, BookingStatus.IN_PROGRESS, BookingStatus.ON_HOLD);

    private final BookingRepository bookings;
    private final VehicleRepository vehicles;
    private final JobCardRepository jobCards;

    public BookingService(BookingRepository bookings, VehicleRepository vehicles, JobCardRepository jobCards) {
        this.bookings = bookings;
        this.vehicles = vehicles;
        this.jobCards = jobCards;
    }

    @Transactional(readOnly = true)
    public List<ServiceBooking> findAll() { return bookings.findAll(); }

    @Transactional(readOnly = true)
    public ServiceBooking findById(Long id) {
        return bookings.findById(id).orElseThrow(() -> new ResourceNotFoundException("Service booking not found: " + id));
    }

    public ServiceBooking create(BookingRequest request) {
        if (bookings.existsByBookingNumberIgnoreCase(request.bookingNumber().trim())) {
            throw new DuplicateResourceException("Booking number already exists");
        }
        Vehicle vehicle = vehicles.findById(request.vehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + request.vehicleId()));
        if (bookings.existsByVehicle_VehicleIdAndBookingDateAndBookingStatusIn(
                request.vehicleId(), request.bookingDate(), ACTIVE_BOOKING_STATUSES)) {
            throw new DuplicateResourceException("An active booking already exists for this vehicle on " + request.bookingDate());
        }
        ServiceBooking booking = new ServiceBooking();
        booking.setVehicle(vehicle);
        apply(booking, request);
        booking.setBookingStatus(BookingStatus.OPEN);
        return bookings.save(booking);
    }

    public ServiceBooking update(Long id, BookingRequest request) {
        ServiceBooking booking = findById(id);
        if (booking.getBookingStatus() == BookingStatus.DELIVERED
                || booking.getBookingStatus() == BookingStatus.CANCELLED) {
            throw new BusinessRuleException("Delivered or cancelled booking cannot be edited");
        }
        if (bookings.existsByBookingNumberIgnoreCaseAndBookingIdNot(request.bookingNumber().trim(), id)) {
            throw new DuplicateResourceException("Booking number already exists");
        }
        if (jobCards.existsByBooking_BookingId(id) && request.bookingStatus() == BookingStatus.CANCELLED) {
            throw new BusinessRuleException("A booking with a job card cannot be cancelled");
        }
        Vehicle vehicle = vehicles.findById(request.vehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + request.vehicleId()));
        if (ACTIVE_BOOKING_STATUSES.contains(booking.getBookingStatus())
                && bookings.existsByVehicle_VehicleIdAndBookingDateAndBookingStatusInAndBookingIdNot(
                        request.vehicleId(), request.bookingDate(), ACTIVE_BOOKING_STATUSES, id)) {
            throw new DuplicateResourceException("An active booking already exists for this vehicle on " + request.bookingDate());
        }
        booking.setVehicle(vehicle);
        apply(booking, request);
        return bookings.save(booking);
    }

    public void delete(Long id) {
        ServiceBooking booking = findById(id);
        if (jobCards.existsByBooking_BookingId(id)) {
            throw new BusinessRuleException("A booking with a job card cannot be deleted");
        }
        bookings.delete(booking);
    }

    public ServiceBooking updateStatus(Long id, String status) {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Booking status is required");
        }
        BookingStatus next;
        try {
            next = BookingStatus.valueOf(status.trim().toUpperCase().replace(' ', '_'));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid booking status: " + status);
        }
        ServiceBooking booking = findById(id);
        if (booking.getBookingStatus() == next) {
            return booking;
        }
        validateTransition(booking.getBookingStatus(), next);
        booking.setBookingStatus(next);
        jobCards.findByBooking_BookingId(id).ifPresent(jobCard -> {
            JobCardStatus nextJobStatus = JobCardStatus.valueOf(next.name());
            jobCard.setJobStatus(nextJobStatus);
            Technician technician = jobCard.getTechnician();
            if (technician != null && technician.getAvailabilityStatus() != AvailabilityStatus.ON_LEAVE) {
                if (nextJobStatus == JobCardStatus.COMPLETED
                        || nextJobStatus == JobCardStatus.DELIVERED
                        || nextJobStatus == JobCardStatus.CANCELLED) {
                    boolean hasOtherActive = jobCards.existsByTechnician_TechnicianIdAndJobCardIdNotAndJobStatusIn(
                            technician.getTechnicianId(), jobCard.getJobCardId(), ACTIVE_JOB_STATUSES);
                    if (!hasOtherActive) {
                        technician.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
                    }
                } else {
                    technician.setAvailabilityStatus(AvailabilityStatus.BUSY);
                }
            }
        });
        return bookings.save(booking);
    }

    private void validateTransition(BookingStatus current, BookingStatus next) {
        if (current == BookingStatus.CANCELLED || current == BookingStatus.DELIVERED) {
            throw new BusinessRuleException("Terminal booking status cannot be changed");
        }
        if (next == BookingStatus.DELIVERED && current != BookingStatus.COMPLETED) {
            throw new BusinessRuleException("Booking must be COMPLETED before delivery");
        }
        if (next == BookingStatus.COMPLETED && current != BookingStatus.IN_PROGRESS && current != BookingStatus.ON_HOLD) {
            throw new BusinessRuleException("Booking must be IN_PROGRESS or ON_HOLD before completion");
        }
        if (next == BookingStatus.IN_PROGRESS && current != BookingStatus.OPEN && current != BookingStatus.ON_HOLD) {
            throw new BusinessRuleException("Booking can enter IN_PROGRESS only from OPEN or ON_HOLD");
        }
    }

    private void apply(ServiceBooking booking, BookingRequest request) {
        booking.setBookingNumber(request.bookingNumber().trim());
        booking.setBookingDate(request.bookingDate());
        booking.setDescription(request.description() == null || request.description().isBlank()
                ? null : request.description().trim());
    }
}

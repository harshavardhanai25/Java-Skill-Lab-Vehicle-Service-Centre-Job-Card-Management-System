package com.vehicle.service.repository;

import com.vehicle.service.domain.BookingStatus;
import com.vehicle.service.domain.ServiceBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<ServiceBooking, Long> {
    Optional<ServiceBooking> findByBookingNumber(String bookingNumber);
    boolean existsByBookingNumber(String bookingNumber);
    boolean existsByBookingNumberIgnoreCase(String bookingNumber);
    boolean existsByBookingNumberIgnoreCaseAndBookingIdNot(String bookingNumber, Long bookingId);
    boolean existsByVehicle_VehicleId(Long vehicleId);
    boolean existsByVehicle_VehicleIdAndBookingDateAndBookingStatusIn(
            Long vehicleId, LocalDate bookingDate, Collection<BookingStatus> statuses);
    boolean existsByVehicle_VehicleIdAndBookingDateAndBookingStatusInAndBookingIdNot(
            Long vehicleId, LocalDate bookingDate, Collection<BookingStatus> statuses, Long bookingId);
}

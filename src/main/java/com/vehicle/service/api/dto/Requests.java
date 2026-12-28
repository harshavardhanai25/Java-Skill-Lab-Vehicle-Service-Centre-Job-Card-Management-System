package com.vehicle.service.api.dto;

import com.vehicle.service.domain.AvailabilityStatus;
import com.vehicle.service.domain.BookingStatus;
import com.vehicle.service.domain.JobCardStatus;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class Requests {
    private Requests() {}

    public record CustomerRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 255, message = "Full name must be between 2 and 255 characters")
            String fullName,

            @NotBlank(message = "Phone number is required")
            @Pattern(regexp = "^[0-9+\\-\\s()]{7,15}$",
                    message = "Phone number must contain 7 to 15 digits (spaces, +, -, () allowed)")
            String phone,

            @Email(message = "Please enter a valid email address")
            @Size(max = 255, message = "Email must not exceed 255 characters")
            String email,

            @Size(max = 500, message = "Address must not exceed 500 characters")
            String address) {}

    public record VehicleRequest(
            @NotNull(message = "Customer is required")
            Long customerId,

            @NotBlank(message = "Registration number is required")
            @Size(min = 4, max = 20, message = "Registration number must be between 4 and 20 characters")
            @Pattern(regexp = "^[A-Za-z0-9\\-\\s]{4,20}$",
                    message = "Registration number may only contain letters, numbers, spaces, and hyphens")
            String registrationNumber,

            @NotBlank(message = "Vehicle make is required")
            @Size(max = 100, message = "Make must not exceed 100 characters")
            String make,

            @NotBlank(message = "Vehicle model is required")
            @Size(max = 100, message = "Model must not exceed 100 characters")
            String model,

            @Min(value = 1886, message = "Year must be 1886 or later")
            @Max(value = 2100, message = "Year must be 2100 or earlier")
            int year,

            @Size(max = 50, message = "Fuel type must not exceed 50 characters")
            String fuelType) {}

    public record BookingRequest(
            @NotBlank(message = "Booking number is required")
            @Size(min = 3, max = 30, message = "Booking number must be between 3 and 30 characters")
            @Pattern(regexp = "^[A-Za-z0-9\\-]{3,30}$",
                    message = "Booking number may only contain letters, numbers, and hyphens")
            String bookingNumber,

            @NotNull(message = "Vehicle is required")
            Long vehicleId,

            @NotNull(message = "Booking date is required")
            LocalDate bookingDate,

            BookingStatus bookingStatus,

            @Size(max = 2000, message = "Description must not exceed 2000 characters")
            String description) {}

    public record TechnicianRequest(
            @NotBlank(message = "Technician code is required")
            @Size(min = 3, max = 20, message = "Technician code must be between 3 and 20 characters")
            @Pattern(regexp = "^[A-Za-z0-9\\-]{3,20}$",
                    message = "Technician code may only contain letters, numbers, and hyphens")
            String technicianCode,

            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 255, message = "Full name must be between 2 and 255 characters")
            String fullName,

            @Size(max = 255, message = "Skill area must not exceed 255 characters")
            String skillArea,

            @Pattern(regexp = "^$|^[0-9+\\-\\s()]{7,15}$",
                    message = "Phone number must contain 7 to 15 digits (spaces, +, -, () allowed)")
            String phone,

            AvailabilityStatus availabilityStatus) {}

    public record JobCardRequest(
            @NotNull(message = "Service booking is required")
            Long bookingId,

            @NotNull(message = "Technician is required")
            Long technicianId,

            @NotNull(message = "Opened date is required")
            LocalDate openedDate,

            LocalDate promisedDate,

            @NotNull(message = "Labour estimate is required")
            @DecimalMin(value = "0.01", inclusive = true, message = "Labour estimate must be at least 0.01")
            @DecimalMax(value = "10000000.00", inclusive = true, message = "Labour estimate must not exceed 10,000,000.00")
            @Digits(integer = 10, fraction = 2, message = "Labour estimate must have at most 2 decimal places")
            BigDecimal labourEstimate,

            JobCardStatus jobStatus,

            @Size(max = 2000, message = "Completion notes must not exceed 2000 characters")
            String completionNotes) {}

    public record StatusRequest(
            @NotBlank(message = "Status is required")
            String status) {}
}

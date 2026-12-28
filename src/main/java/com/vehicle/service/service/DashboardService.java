package com.vehicle.service.service;

import com.vehicle.service.api.dto.DashboardSummary;
import com.vehicle.service.domain.*;
import com.vehicle.service.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DashboardService {
    private final CustomerRepository customers;
    private final VehicleRepository vehicles;
    private final TechnicianRepository technicians;
    private final BookingRepository bookings;
    private final JobCardRepository jobCards;

    public DashboardService(
            CustomerRepository customers,
            VehicleRepository vehicles,
            TechnicianRepository technicians,
            BookingRepository bookings,
            JobCardRepository jobCards) {
        this.customers = customers;
        this.vehicles = vehicles;
        this.technicians = technicians;
        this.bookings = bookings;
        this.jobCards = jobCards;
    }

    public DashboardSummary getSummary() {
        List<Technician> allTechnicians = technicians.findAll();
        List<ServiceBooking> allBookings = bookings.findAll();
        List<JobCard> allJobCards = jobCards.findAll();

        Map<String, Long> bookingStatusCounts = new LinkedHashMap<>();
        for (BookingStatus status : BookingStatus.values()) {
            bookingStatusCounts.put(status.name(), 0L);
        }
        for (ServiceBooking b : allBookings) {
            bookingStatusCounts.merge(b.getBookingStatus().name(), 1L, Long::sum);
        }

        Map<String, Long> jobCardStatusCounts = new LinkedHashMap<>();
        for (JobCardStatus status : JobCardStatus.values()) {
            jobCardStatusCounts.put(status.name(), 0L);
        }
        BigDecimal activeEstimate = BigDecimal.ZERO;
        BigDecimal completedEstimate = BigDecimal.ZERO;
        BigDecimal totalEstimate = BigDecimal.ZERO;
        for (JobCard jc : allJobCards) {
            JobCardStatus st = jc.getJobStatus();
            jobCardStatusCounts.merge(st.name(), 1L, Long::sum);
            BigDecimal est = jc.getLabourEstimate() == null ? BigDecimal.ZERO : jc.getLabourEstimate();
            if (st != JobCardStatus.CANCELLED) {
                totalEstimate = totalEstimate.add(est);
            }
            if (st == JobCardStatus.OPEN || st == JobCardStatus.IN_PROGRESS || st == JobCardStatus.ON_HOLD) {
                activeEstimate = activeEstimate.add(est);
            } else if (st == JobCardStatus.COMPLETED || st == JobCardStatus.DELIVERED) {
                completedEstimate = completedEstimate.add(est);
            }
        }

        Map<String, Long> technicianStatusCounts = new LinkedHashMap<>();
        for (AvailabilityStatus status : AvailabilityStatus.values()) {
            technicianStatusCounts.put(status.name(), 0L);
        }
        for (Technician t : allTechnicians) {
            technicianStatusCounts.merge(t.getAvailabilityStatus().name(), 1L, Long::sum);
        }

        List<JobCard> recentJobCards = allJobCards.stream()
                .sorted(Comparator.comparing(JobCard::getJobCardId, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(5)
                .toList();

        return new DashboardSummary(
                customers.count(),
                vehicles.count(),
                allTechnicians.size(),
                allBookings.size(),
                allJobCards.size(),
                bookingStatusCounts,
                jobCardStatusCounts,
                technicianStatusCounts,
                activeEstimate,
                completedEstimate,
                totalEstimate,
                recentJobCards
        );
    }
}

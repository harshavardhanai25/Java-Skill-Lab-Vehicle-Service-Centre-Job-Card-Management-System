package com.vehicle.service.api.dto;

import com.vehicle.service.domain.JobCard;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record DashboardSummary(
        long customerCount,
        long vehicleCount,
        long technicianCount,
        long bookingCount,
        long jobCardCount,
        Map<String, Long> bookingStatusCounts,
        Map<String, Long> jobCardStatusCounts,
        Map<String, Long> technicianStatusCounts,
        BigDecimal activeLabourEstimate,
        BigDecimal completedLabourEstimate,
        BigDecimal totalLabourEstimate,
        List<JobCard> recentJobCards) {}

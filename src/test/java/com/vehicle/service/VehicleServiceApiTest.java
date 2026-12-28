package com.vehicle.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class VehicleServiceApiTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void createsCustomerAndRejectsInvalidInput() throws Exception {
        mvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Test Customer","phone":"1234567890","email":"test@example.com","address":"Chennai"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").exists());

        mvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"\",\"phone\":\"abc\",\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.fullName").exists())
                .andExpect(jsonPath("$.fields.phone").exists())
                .andExpect(jsonPath("$.fields.email").exists());
    }

    @Test
    void rejectsDuplicateVehicleRegistrationNumber() throws Exception {
        String customerResp = mvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Vehicle Owner","phone":"9999999999","email":"owner@example.com","address":"Delhi"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long customerId = extractId(customerResp, "customerId");

        String vehicle = """
                {"customerId":%d,"registrationNumber":"TN01XX0001","make":"Honda","model":"City","year":2024,"fuelType":"Petrol"}
                """.formatted(customerId);
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON).content(vehicle))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON).content(vehicle))
                .andExpect(status().isConflict());
    }

    @Test
    void jobCardCannotBeDeleted() throws Exception {
        mvc.perform(delete("/api/job-cards/999"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    if (status != 404 && status != 409) {
                        throw new AssertionError("Expected 404 or 409, got " + status);
                    }
                });
    }

    @Test
    void dashboardSummaryAndCsvExportWorkEndToEnd() throws Exception {
        String customerResp = mvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Anil Sharma","phone":"9876543210","email":"anil@example.com","address":"Bengaluru"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long customerId = extractId(customerResp, "customerId");

        String vehicleResp = mvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"registrationNumber":"KA01AB9999","make":"Hyundai","model":"i20","year":2023,"fuelType":"Petrol"}
                                """.formatted(customerId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long vehicleId = extractId(vehicleResp, "vehicleId");

        String techResp = mvc.perform(post("/api/technicians")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"technicianCode":"TECH-101","fullName":"Kiran Rao","skillArea":"Diagnostics","phone":"9123456789","availabilityStatus":"AVAILABLE"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long technicianId = extractId(techResp, "technicianId");

        String bookingResp = mvc.perform(post("/api/service-bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingNumber":"BK-TEST-101","vehicleId":%d,"bookingDate":"2026-12-20","description":"Brake inspection"}
                                """.formatted(vehicleId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long bookingId = extractId(bookingResp, "bookingId");

        // Reject invalid date order on job card
        mvc.perform(post("/api/job-cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingId":%d,"technicianId":%d,"openedDate":"2026-12-21","promisedDate":"2026-12-20","labourEstimate":1500.00,"jobStatus":"IN_PROGRESS"}
                                """.formatted(bookingId, technicianId)))
                .andExpect(status().isConflict());

        // Create valid job card
        String jcResp = mvc.perform(post("/api/job-cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingId":%d,"technicianId":%d,"openedDate":"2026-12-21","promisedDate":"2026-12-23","labourEstimate":2500.50,"jobStatus":"IN_PROGRESS","completionNotes":"Front pads checked"}
                                """.formatted(bookingId, technicianId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long jobCardId = extractId(jcResp, "jobCardId");

        // Dashboard summary endpoint
        mvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerCount").value(1))
                .andExpect(jsonPath("$.vehicleCount").value(1))
                .andExpect(jsonPath("$.technicianCount").value(1))
                .andExpect(jsonPath("$.bookingCount").value(1))
                .andExpect(jsonPath("$.jobCardCount").value(1))
                .andExpect(jsonPath("$.activeLabourEstimate").value(2500.50))
                .andExpect(jsonPath("$.jobCardStatusCounts.IN_PROGRESS").value(1))
                .andExpect(jsonPath("$.technicianStatusCounts.BUSY").value(1))
                .andExpect(jsonPath("$.recentJobCards[0].jobCardId").value(jobCardId));

        // CSV export endpoint
        mvc.perform(get("/api/job-cards/export"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string("Content-Disposition", containsString("job-cards.csv")))
                .andExpect(content().string(containsString("BK-TEST-101")))
                .andExpect(content().string(containsString("KA01AB9999")))
                .andExpect(content().string(containsString("2500.50")));

        // Complete job card releases technician back to AVAILABLE
        mvc.perform(patch("/api/job-cards/" + jobCardId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobStatus").value("COMPLETED"));

        mvc.perform(get("/api/technicians/" + technicianId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availabilityStatus").value("AVAILABLE"));

        // Delivered terminal state cannot be reopened, and cannot delete job card
        mvc.perform(delete("/api/job-cards/" + jobCardId))
                .andExpect(status().isConflict());
    }

    private long extractId(String json, String field) {
        String key = "\"" + field + "\":";
        int start = json.indexOf(key) + key.length();
        int end = start;
        while (end < json.length() && Character.isDigit(json.charAt(end))) {
            end++;
        }
        return Long.parseLong(json.substring(start, end));
    }
}

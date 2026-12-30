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

    @Test
    void allowsDeletingTechnicianOnlyAfterDeliveredOrCancelled() throws Exception {
        String cResp = mvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Tech Test Owner","phone":"9876543211","email":"tt@example.com","address":"Bengaluru"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long customerId = extractId(cResp, "customerId");

        String vResp = mvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"registrationNumber":"KA09TT0001","make":"Maruti","model":"Baleno","year":2024,"fuelType":"Petrol"}
                                """.formatted(customerId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long vehicleId = extractId(vResp, "vehicleId");

        // Case 1: IN_PROGRESS -> COMPLETED (blocked), then DELIVERED (allowed, history kept)
        long tech1 = extractId(mvc.perform(post("/api/technicians")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"technicianCode":"TECH-DEL1","fullName":"Former Tech One","skillArea":"Engine","phone":"9876500001","availabilityStatus":"AVAILABLE"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "technicianId");

        long booking1 = extractId(mvc.perform(post("/api/service-bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingNumber":"BK-DEL-001","vehicleId":%d,"bookingDate":"2026-12-25","description":"Service 1"}
                                """.formatted(vehicleId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "bookingId");

        long jc1 = extractId(mvc.perform(post("/api/job-cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingId":%d,"technicianId":%d,"openedDate":"2026-12-25","labourEstimate":1200.00,"jobStatus":"IN_PROGRESS"}
                                """.formatted(booking1, tech1)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "jobCardId");

        mvc.perform(delete("/api/technicians/" + tech1)).andExpect(status().isConflict());

        mvc.perform(patch("/api/job-cards/" + jc1 + "/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/technicians/" + tech1)).andExpect(status().isConflict());

        mvc.perform(patch("/api/job-cards/" + jc1 + "/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isOk());

        // Delivered booking and job card cannot be edited
        mvc.perform(put("/api/job-cards/" + jc1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingId":%d,"technicianId":%d,"openedDate":"2026-12-25","labourEstimate":1500.00}
                                """.formatted(booking1, tech1)))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/service-bookings/" + booking1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingNumber":"BK-DEL-001","vehicleId":%d,"bookingDate":"2026-12-25","description":"Edited"}
                                """.formatted(vehicleId)))
                .andExpect(status().isConflict());

        mvc.perform(delete("/api/technicians/" + tech1)).andExpect(status().isNoContent());
        mvc.perform(get("/api/technicians/" + tech1)).andExpect(status().isNotFound());
        mvc.perform(get("/api/job-cards/" + jc1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobStatus").value("DELIVERED"))
                .andExpect(jsonPath("$.technician").doesNotExist());

        // Case 2: CANCELLED (allowed, history kept)
        long tech2 = extractId(mvc.perform(post("/api/technicians")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"technicianCode":"TECH-DEL2","fullName":"Former Tech Two","skillArea":"AC","phone":"9876500002","availabilityStatus":"AVAILABLE"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "technicianId");

        long booking2 = extractId(mvc.perform(post("/api/service-bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingNumber":"BK-DEL-002","vehicleId":%d,"bookingDate":"2026-12-26","description":"Service 2"}
                                """.formatted(vehicleId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "bookingId");

        long jc2 = extractId(mvc.perform(post("/api/job-cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingId":%d,"technicianId":%d,"openedDate":"2026-12-26","labourEstimate":800.00,"jobStatus":"OPEN"}
                                """.formatted(booking2, tech2)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "jobCardId");

        mvc.perform(patch("/api/job-cards/" + jc2 + "/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isOk());

        // Cancelled booking and job card cannot be edited
        mvc.perform(put("/api/job-cards/" + jc2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingId":%d,"technicianId":%d,"openedDate":"2026-12-26","labourEstimate":900.00}
                                """.formatted(booking2, tech2)))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/service-bookings/" + booking2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingNumber":"BK-DEL-002","vehicleId":%d,"bookingDate":"2026-12-26","description":"Edited"}
                                """.formatted(vehicleId)))
                .andExpect(status().isConflict());

        mvc.perform(delete("/api/technicians/" + tech2)).andExpect(status().isNoContent());
        mvc.perform(get("/api/job-cards/" + jc2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.technician").doesNotExist());
    }

    @Test
    void rejectsDuplicatePhonesEmailsAndActiveVehicleDateBookings() throws Exception {
        // Customer phone & email uniqueness (including formatting and case differences)
        mvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Unique Owner","phone":"91111 22222","email":"Unique@Example.com","address":"Mysuru"}
                                """))
                .andExpect(status().isCreated());

        // Same phone (no space) -> 409
        mvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Dup Phone","phone":"9111122222","email":"other1@example.com"}
                                """))
                .andExpect(status().isConflict());

        // Same email (different case) -> 409
        mvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Dup Email","phone":"9111133333","email":"unique@example.com"}
                                """))
                .andExpect(status().isConflict());

        // Multiple customers with null email are allowed
        mvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"No Email 1","phone":"9111144444"}
                                """))
                .andExpect(status().isCreated());
        long customerId = extractId(mvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"No Email 2","phone":"9111155555"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "customerId");

        // Technician phone uniqueness (formatted vs plain)
        mvc.perform(post("/api/technicians")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"technicianCode":"TECH-U1","fullName":"Tech One","phone":"92222-33333","availabilityStatus":"AVAILABLE"}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/technicians")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"technicianCode":"TECH-U2","fullName":"Tech Two","phone":"9222233333","availabilityStatus":"AVAILABLE"}
                                """))
                .andExpect(status().isConflict());

        // Active booking uniqueness per vehicle + date (rebooking allowed after CANCELLED)
        long vehicleId = extractId(mvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"registrationNumber":"KA08UQ0001","make":"Tata","model":"Punch","year":2024,"fuelType":"Petrol"}
                                """.formatted(customerId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "vehicleId");

        long b1 = extractId(mvc.perform(post("/api/service-bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingNumber":"BK-UQ-001","vehicleId":%d,"bookingDate":"2026-12-31","description":"First"}
                                """.formatted(vehicleId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "bookingId");

        mvc.perform(post("/api/service-bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingNumber":"BK-UQ-002","vehicleId":%d,"bookingDate":"2026-12-31","description":"Duplicate active"}
                                """.formatted(vehicleId)))
                .andExpect(status().isConflict());

        mvc.perform(patch("/api/service-bookings/" + b1 + "/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/service-bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingNumber":"BK-UQ-003","vehicleId":%d,"bookingDate":"2026-12-31","description":"Rebooked"}
                                """.formatted(vehicleId)))
                .andExpect(status().isCreated());
    }

    @Test
    void allowsSimpleUserChosenIds() throws Exception {
        long customerId = extractId(mvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Simple Id User","phone":"9333344444","email":"simple@example.com"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "customerId");

        long vehicleId = extractId(mvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"registrationNumber":"V1","make":"Honda","model":"Activa","year":2025,"fuelType":"Petrol"}
                                """.formatted(customerId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "vehicleId");

        mvc.perform(post("/api/technicians")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"technicianCode":"T1","fullName":"Tech Simple","availabilityStatus":"AVAILABLE"}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/service-bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingNumber":"1","vehicleId":%d,"bookingDate":"2026-12-30","description":"Quick check"}
                                """.formatted(vehicleId)))
                .andExpect(status().isCreated());
    }

    @Test
    void blocksSettingAssignedTechnicianToOnLeaveUntilReassigned() throws Exception {
        long customerId = extractId(mvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Leave Rule Owner","phone":"9444455555","email":"leave@example.com"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "customerId");

        long vehicleId = extractId(mvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"registrationNumber":"LV1","make":"Maruti","model":"Alto","year":2024,"fuelType":"Petrol"}
                                """.formatted(customerId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "vehicleId");

        long techA = extractId(mvc.perform(post("/api/technicians")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"technicianCode":"TA1","fullName":"Tech A","availabilityStatus":"AVAILABLE"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "technicianId");

        long techB = extractId(mvc.perform(post("/api/technicians")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"technicianCode":"TB1","fullName":"Tech B","availabilityStatus":"AVAILABLE"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "technicianId");

        long bookingId = extractId(mvc.perform(post("/api/service-bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingNumber":"BLV1","vehicleId":%d,"bookingDate":"2026-12-30","description":"Engine check"}
                                """.formatted(vehicleId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "bookingId");

        long jobCardId = extractId(mvc.perform(post("/api/job-cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingId":%d,"technicianId":%d,"openedDate":"2026-12-30","labourEstimate":1000.00,"jobStatus":"IN_PROGRESS"}
                                """.formatted(bookingId, techA)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "jobCardId");

        // Cannot set techA to AVAILABLE or ON_LEAVE while assigned to active job card
        mvc.perform(put("/api/technicians/" + techA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"technicianCode":"TA1","fullName":"Tech A","availabilityStatus":"AVAILABLE"}
                                """))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/technicians/" + techA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"technicianCode":"TA1","fullName":"Tech A","availabilityStatus":"ON_LEAVE"}
                                """))
                .andExpect(status().isConflict());

        // Reassign job card to techB
        mvc.perform(put("/api/job-cards/" + jobCardId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingId":%d,"technicianId":%d,"openedDate":"2026-12-30","labourEstimate":1000.00}
                                """.formatted(bookingId, techB)))
                .andExpect(status().isOk());

        // Now techA can be set to ON_LEAVE
        mvc.perform(put("/api/technicians/" + techA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"technicianCode":"TA1","fullName":"Tech A","availabilityStatus":"ON_LEAVE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availabilityStatus").value("ON_LEAVE"));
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

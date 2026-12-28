package com.vehicle.service.api;

import com.vehicle.service.api.dto.Requests.JobCardRequest;
import com.vehicle.service.api.dto.Requests.StatusRequest;
import com.vehicle.service.domain.JobCard;
import com.vehicle.service.service.JobCardService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/job-cards")
public class JobCardController {
    private final JobCardService service;
    public JobCardController(JobCardService service) { this.service = service; }

    @GetMapping public List<JobCard> all() { return service.findAll(); }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> exportCsv() {
        List<JobCard> cards = service.findAll();
        StringBuilder csv = new StringBuilder();
        csv.append("JobCardId,BookingNumber,VehicleRegNo,CustomerName,TechnicianCode,TechnicianName,OpenedDate,PromisedDate,LabourEstimate,Status,CompletionNotes\n");
        for (JobCard jc : cards) {
            csv.append(csvCell(jc.getJobCardId())).append(',')
               .append(csvCell(jc.getBooking() != null ? jc.getBooking().getBookingNumber() : "")).append(',')
               .append(csvCell(jc.getBooking() != null && jc.getBooking().getVehicle() != null ? jc.getBooking().getVehicle().getRegistrationNumber() : "")).append(',')
               .append(csvCell(jc.getBooking() != null && jc.getBooking().getVehicle() != null && jc.getBooking().getVehicle().getCustomer() != null ? jc.getBooking().getVehicle().getCustomer().getFullName() : "")).append(',')
               .append(csvCell(jc.getTechnician() != null ? jc.getTechnician().getTechnicianCode() : "")).append(',')
               .append(csvCell(jc.getTechnician() != null ? jc.getTechnician().getFullName() : "")).append(',')
               .append(csvCell(jc.getOpenedDate())).append(',')
               .append(csvCell(jc.getPromisedDate())).append(',')
               .append(csvCell(jc.getLabourEstimate())).append(',')
               .append(csvCell(jc.getJobStatus())).append(',')
               .append(csvCell(jc.getCompletionNotes()))
               .append('\n');
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"job-cards.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/{id}") public JobCard one(@PathVariable Long id) { return service.findById(id); }

    @PostMapping
    public ResponseEntity<JobCard> create(@Valid @RequestBody JobCardRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public JobCard update(@PathVariable Long id, @Valid @RequestBody JobCardRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public JobCard status(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return service.updateStatus(id, request.status());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private String csvCell(Object raw) {
        if (raw == null) return "";
        String value = raw.toString();
        if (!value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0) {
            value = "'" + value;
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        if (!needsQuotes) return value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}

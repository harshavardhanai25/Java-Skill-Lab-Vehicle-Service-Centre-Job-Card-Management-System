package com.vehicle.service.service;

import com.vehicle.service.api.dto.Requests.TechnicianRequest;
import com.vehicle.service.domain.AvailabilityStatus;
import com.vehicle.service.domain.JobCard;
import com.vehicle.service.domain.JobCardStatus;
import com.vehicle.service.domain.Technician;
import com.vehicle.service.exception.BusinessRuleException;
import com.vehicle.service.exception.DuplicateResourceException;
import com.vehicle.service.exception.ResourceNotFoundException;
import com.vehicle.service.repository.JobCardRepository;
import com.vehicle.service.repository.TechnicianRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class TechnicianService {
    private static final List<JobCardStatus> ACTIVE_JOB_STATUSES =
            List.of(JobCardStatus.OPEN, JobCardStatus.IN_PROGRESS, JobCardStatus.ON_HOLD);
    private static final List<JobCardStatus> TERMINAL_JOB_STATUSES =
            List.of(JobCardStatus.DELIVERED, JobCardStatus.CANCELLED);

    private final TechnicianRepository technicians;
    private final JobCardRepository jobCards;

    public TechnicianService(TechnicianRepository technicians, JobCardRepository jobCards) {
        this.technicians = technicians;
        this.jobCards = jobCards;
    }

    @Transactional(readOnly = true)
    public List<Technician> findAll() { return technicians.findAll(); }

    @Transactional(readOnly = true)
    public Technician findById(Long id) {
        return technicians.findById(id).orElseThrow(() -> new ResourceNotFoundException("Technician not found: " + id));
    }

    public Technician create(TechnicianRequest request) {
        String code = request.technicianCode().trim().toUpperCase();
        String phone = normalizePhone(request.phone());
        if (technicians.existsByTechnicianCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Technician code already exists");
        }
        if (phone != null && technicians.existsByPhone(phone)) {
            throw new DuplicateResourceException("A technician with this phone number already exists");
        }
        Technician technician = new Technician();
        apply(technician, request, code, phone);
        return technicians.save(technician);
    }

    public Technician update(Long id, TechnicianRequest request) {
        Technician technician = findById(id);
        String code = request.technicianCode().trim().toUpperCase();
        String phone = normalizePhone(request.phone());
        if (technicians.existsByTechnicianCodeIgnoreCaseAndTechnicianIdNot(code, id)) {
            throw new DuplicateResourceException("Technician code already exists");
        }
        if (phone != null && technicians.existsByPhoneAndTechnicianIdNot(phone, id)) {
            throw new DuplicateResourceException("A technician with this phone number already exists");
        }
        if (request.availabilityStatus() != null
                && request.availabilityStatus() != AvailabilityStatus.BUSY
                && jobCards.existsByTechnician_TechnicianIdAndJobStatusIn(id, ACTIVE_JOB_STATUSES)) {
            throw new BusinessRuleException(
                    "Technician must stay BUSY while assigned to active job cards. Reassign or complete the job card first.");
        }
        apply(technician, request, code, phone);
        return technicians.save(technician);
    }

    public void delete(Long id) {
        Technician technician = findById(id);
        if (jobCards.existsByTechnician_TechnicianIdAndJobStatusNotIn(id, TERMINAL_JOB_STATUSES)) {
            throw new BusinessRuleException(
                    "Technician cannot be deleted while assigned to non-terminal job cards (must be DELIVERED or CANCELLED)");
        }
        List<JobCard> closedCards = jobCards.findByTechnician_TechnicianId(id);
        if (!closedCards.isEmpty()) {
            for (JobCard card : closedCards) {
                card.setTechnician(null);
            }
            jobCards.saveAllAndFlush(closedCards);
        }
        technicians.delete(technician);
    }

    private void apply(Technician technician, TechnicianRequest request, String code, String phone) {
        technician.setTechnicianCode(code);
        technician.setFullName(request.fullName().trim());
        technician.setSkillArea(request.skillArea() == null || request.skillArea().isBlank() ? null : request.skillArea().trim());
        technician.setPhone(phone);
        if (request.availabilityStatus() != null) technician.setAvailabilityStatus(request.availabilityStatus());
    }

    private String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) return null;
        return phone.trim().replaceAll("[\\s\\-()]", "");
    }
}

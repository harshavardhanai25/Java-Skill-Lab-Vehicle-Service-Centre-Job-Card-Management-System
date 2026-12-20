package com.vehicle.service.service;

import com.vehicle.service.api.dto.Requests.TechnicianRequest;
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
        if (technicians.existsByTechnicianCodeIgnoreCase(request.technicianCode().trim())) {
            throw new DuplicateResourceException("Technician code already exists");
        }
        Technician technician = new Technician();
        apply(technician, request);
        return technicians.save(technician);
    }

    public Technician update(Long id, TechnicianRequest request) {
        Technician technician = findById(id);
        if (technicians.existsByTechnicianCodeIgnoreCaseAndTechnicianIdNot(request.technicianCode().trim(), id)) {
            throw new DuplicateResourceException("Technician code already exists");
        }
        apply(technician, request);
        return technicians.save(technician);
    }

    public void delete(Long id) {
        Technician technician = findById(id);
        if (jobCards.existsByTechnician_TechnicianId(id)) {
            throw new BusinessRuleException("Technician cannot be deleted because job cards are assigned");
        }
        technicians.delete(technician);
    }

    private void apply(Technician technician, TechnicianRequest request) {
        technician.setTechnicianCode(request.technicianCode().trim().toUpperCase());
        technician.setFullName(request.fullName().trim());
        technician.setSkillArea(request.skillArea() == null || request.skillArea().isBlank() ? null : request.skillArea().trim());
        technician.setPhone(request.phone() == null || request.phone().isBlank() ? null : request.phone().trim());
        if (request.availabilityStatus() != null) technician.setAvailabilityStatus(request.availabilityStatus());
    }
}

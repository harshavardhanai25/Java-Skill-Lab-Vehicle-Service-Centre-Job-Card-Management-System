package com.vehicle.service.repository;

import com.vehicle.service.domain.Technician;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TechnicianRepository extends JpaRepository<Technician, Long> {
    Optional<Technician> findByTechnicianCode(String technicianCode);
    boolean existsByTechnicianCodeIgnoreCase(String technicianCode);
    boolean existsByTechnicianCodeIgnoreCaseAndTechnicianIdNot(String technicianCode, Long technicianId);
    boolean existsByPhone(String phone);
    boolean existsByPhoneAndTechnicianIdNot(String phone, Long technicianId);
}

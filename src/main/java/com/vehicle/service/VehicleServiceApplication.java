package com.vehicle.service;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@OpenAPIDefinition(
        info = @Info(
                title = "Vehicle Service Centre Job Card Management API",
                version = "1.0.0",
                description = "REST API for managing customers, vehicles, technicians, service bookings, job cards, dashboard analytics, and CSV exports."
        )
)
@SpringBootApplication
public class VehicleServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(VehicleServiceApplication.class, args);
    }
}

// TypeScript models matching the Spring Boot backend entities and DTOs.

export interface Customer {
  customerId?: number;
  fullName: string;
  phone: string;
  email?: string;
  address?: string;
}

export interface CustomerRequest {
  fullName: string;
  phone: string;
  email: string | null;
  address: string | null;
}

export interface Vehicle {
  vehicleId?: number;
  customer?: Customer;
  registrationNumber: string;
  make: string;
  model: string;
  year: number;
  fuelType?: string;
}

export interface VehicleRequest {
  customerId: number;
  registrationNumber: string;
  make: string;
  model: string;
  year: number;
  fuelType: string | null;
}

export interface Technician {
  technicianId?: number;
  technicianCode: string;
  fullName: string;
  skillArea?: string;
  phone?: string;
  availabilityStatus: string; // AVAILABLE, BUSY, ON_LEAVE
}

export interface TechnicianRequest {
  technicianCode: string;
  fullName: string;
  skillArea: string | null;
  phone: string | null;
  availabilityStatus: string;
}

export interface ServiceBooking {
  bookingId?: number;
  bookingNumber: string;
  vehicle?: Vehicle;
  bookingDate: string; // YYYY-MM-DD
  bookingStatus: string; // OPEN, IN_PROGRESS, ON_HOLD, COMPLETED, CANCELLED, DELIVERED
  description?: string;
}

export interface BookingRequest {
  bookingNumber: string;
  vehicleId: number;
  bookingDate: string;
  description: string | null;
}

export interface JobCard {
  jobCardId?: number;
  booking?: ServiceBooking;
  technician?: Technician;
  openedDate: string; // YYYY-MM-DD
  promisedDate?: string; // YYYY-MM-DD
  labourEstimate: number;
  jobStatus: string; // OPEN, IN_PROGRESS, ON_HOLD, COMPLETED, CANCELLED, DELIVERED
  completionNotes?: string;
}

export interface JobCardRequest {
  bookingId: number;
  technicianId: number;
  openedDate: string;
  promisedDate: string | null;
  labourEstimate: number;
  jobStatus: string;
  completionNotes: string | null;
}

export interface DashboardSummary {
  customerCount: number;
  vehicleCount: number;
  technicianCount: number;
  bookingCount: number;
  jobCardCount: number;
  bookingStatusCounts: Record<string, number>;
  jobCardStatusCounts: Record<string, number>;
  technicianStatusCounts: Record<string, number>;
  activeLabourEstimate: number;
  completedLabourEstimate: number;
  totalLabourEstimate: number;
  recentJobCards: JobCard[];
}

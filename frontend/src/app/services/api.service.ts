import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  BookingRequest,
  Customer,
  CustomerRequest,
  DashboardSummary,
  JobCard,
  JobCardRequest,
  ServiceBooking,
  Technician,
  TechnicianRequest,
  Vehicle,
  VehicleRequest
} from '../models/models';

// Single service calling all Spring Boot REST API endpoints.
// "/api" is forwarded to http://localhost:8080 by proxy.conf.json during `npm start`.
@Injectable({ providedIn: 'root' })
export class ApiService {
  private apiUrl = '/api';

  constructor(private http: HttpClient) {}

  // ---------- Dashboard Analytics ----------
  getDashboardSummary(): Observable<DashboardSummary> {
    return this.http.get<DashboardSummary>(`${this.apiUrl}/dashboard/summary`);
  }

  // ---------- Customers ----------
  getCustomers(): Observable<Customer[]> {
    return this.http.get<Customer[]>(`${this.apiUrl}/customers`);
  }
  getCustomer(id: number): Observable<Customer> {
    return this.http.get<Customer>(`${this.apiUrl}/customers/${id}`);
  }
  createCustomer(data: CustomerRequest): Observable<Customer> {
    return this.http.post<Customer>(`${this.apiUrl}/customers`, data);
  }
  updateCustomer(id: number, data: CustomerRequest): Observable<Customer> {
    return this.http.put<Customer>(`${this.apiUrl}/customers/${id}`, data);
  }
  deleteCustomer(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/customers/${id}`);
  }

  // ---------- Vehicles ----------
  getVehicles(): Observable<Vehicle[]> {
    return this.http.get<Vehicle[]>(`${this.apiUrl}/vehicles`);
  }
  getVehicle(id: number): Observable<Vehicle> {
    return this.http.get<Vehicle>(`${this.apiUrl}/vehicles/${id}`);
  }
  createVehicle(data: VehicleRequest): Observable<Vehicle> {
    return this.http.post<Vehicle>(`${this.apiUrl}/vehicles`, data);
  }
  updateVehicle(id: number, data: VehicleRequest): Observable<Vehicle> {
    return this.http.put<Vehicle>(`${this.apiUrl}/vehicles/${id}`, data);
  }
  deleteVehicle(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/vehicles/${id}`);
  }

  // ---------- Technicians ----------
  getTechnicians(): Observable<Technician[]> {
    return this.http.get<Technician[]>(`${this.apiUrl}/technicians`);
  }
  getTechnician(id: number): Observable<Technician> {
    return this.http.get<Technician>(`${this.apiUrl}/technicians/${id}`);
  }
  createTechnician(data: TechnicianRequest): Observable<Technician> {
    return this.http.post<Technician>(`${this.apiUrl}/technicians`, data);
  }
  updateTechnician(id: number, data: TechnicianRequest): Observable<Technician> {
    return this.http.put<Technician>(`${this.apiUrl}/technicians/${id}`, data);
  }
  deleteTechnician(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/technicians/${id}`);
  }

  // ---------- Service Bookings ----------
  getBookings(): Observable<ServiceBooking[]> {
    return this.http.get<ServiceBooking[]>(`${this.apiUrl}/service-bookings`);
  }
  getBooking(id: number): Observable<ServiceBooking> {
    return this.http.get<ServiceBooking>(`${this.apiUrl}/service-bookings/${id}`);
  }
  createBooking(data: BookingRequest): Observable<ServiceBooking> {
    return this.http.post<ServiceBooking>(`${this.apiUrl}/service-bookings`, data);
  }
  updateBooking(id: number, data: BookingRequest): Observable<ServiceBooking> {
    return this.http.put<ServiceBooking>(`${this.apiUrl}/service-bookings/${id}`, data);
  }
  updateBookingStatus(id: number, status: string): Observable<ServiceBooking> {
    return this.http.patch<ServiceBooking>(`${this.apiUrl}/service-bookings/${id}/status`, { status });
  }
  deleteBooking(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/service-bookings/${id}`);
  }

  // ---------- Job Cards (cannot be deleted per backend rule) ----------
  getJobCards(): Observable<JobCard[]> {
    return this.http.get<JobCard[]>(`${this.apiUrl}/job-cards`);
  }
  getJobCard(id: number): Observable<JobCard> {
    return this.http.get<JobCard>(`${this.apiUrl}/job-cards/${id}`);
  }
  createJobCard(data: JobCardRequest): Observable<JobCard> {
    return this.http.post<JobCard>(`${this.apiUrl}/job-cards`, data);
  }
  updateJobCard(id: number, data: JobCardRequest): Observable<JobCard> {
    return this.http.put<JobCard>(`${this.apiUrl}/job-cards/${id}`, data);
  }
  updateJobCardStatus(id: number, status: string): Observable<JobCard> {
    return this.http.patch<JobCard>(`${this.apiUrl}/job-cards/${id}/status`, { status });
  }
  exportJobCardsCsv(): Observable<Blob> {
    return this.http.get(`${this.apiUrl}/job-cards/export`, { responseType: 'blob' });
  }

  // Simple helper to read an error message from Spring Boot responses.
  getErrorMessage(err: any): string {
    if (err?.status === 0) {
      return 'Cannot reach the backend server. Please make sure Spring Boot is running on port 8080.';
    }
    if (err?.error?.fields) {
      return Object.entries(err.error.fields)
        .map(([field, msg]) => `${field}: ${msg}`)
        .join(' | ');
    }
    if (err?.error?.message) {
      return err.error.message;
    }
    return 'Something went wrong. Please try again.';
  }
}

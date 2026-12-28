import { Component, OnInit, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize, forkJoin } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { Customer, Vehicle, VehicleRequest } from '../../models/models';
import { HasUnsavedChanges } from '../../guards/unsaved-changes.guard';

@Component({
  selector: 'app-vehicles',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './vehicles.component.html'
})
export class VehiclesComponent implements OnInit, HasUnsavedChanges {
  @ViewChild('vehicleForm') vehicleForm?: NgForm;

  vehicles: Vehicle[] = [];
  customers: Customer[] = [];
  searchTerm = '';
  form = {
    customerId: '',
    registrationNumber: '',
    make: '',
    model: '',
    year: new Date().getFullYear(),
    fuelType: 'Petrol'
  };
  editingId: number | null = null;
  loading = false;
  submitting = false;
  deletingId: number | null = null;
  submitted = false;
  message = '';
  error = '';

  constructor(
    private api: ApiService,
    private route: ActivatedRoute,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.loadData();
    this.route.paramMap.subscribe(params => {
      const idParam = params.get('id');
      if (idParam) {
        const id = Number(idParam);
        if (!Number.isInteger(id) || id <= 0) {
          this.error = 'Invalid vehicle ID in route.';
          return;
        }
        this.loadVehicleForEdit(id);
      } else {
        this.editingId = null;
      }
    });
  }

  hasUnsavedChanges(): boolean {
    return !!this.vehicleForm?.dirty && !this.submitting;
  }

  get filteredVehicles(): Vehicle[] {
    const q = this.searchTerm.trim().toLowerCase();
    if (!q) return this.vehicles;
    return this.vehicles.filter(v =>
      v.registrationNumber.toLowerCase().includes(q) ||
      v.make.toLowerCase().includes(q) ||
      v.model.toLowerCase().includes(q) ||
      (v.customer?.fullName || '').toLowerCase().includes(q) ||
      (v.fuelType || '').toLowerCase().includes(q)
    );
  }

  loadData(): void {
    this.loading = true;
    forkJoin({
      vehicles: this.api.getVehicles(),
      customers: this.api.getCustomers()
    })
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: ({ vehicles, customers }) => {
          this.vehicles = vehicles;
          this.customers = customers;
        },
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  private loadVehicleForEdit(id: number): void {
    this.error = '';
    this.api.getVehicle(id).subscribe({
      next: v => {
        this.editingId = v.vehicleId!;
        this.form = {
          customerId: String(v.customer?.customerId || ''),
          registrationNumber: v.registrationNumber,
          make: v.make,
          model: v.model,
          year: v.year,
          fuelType: v.fuelType || 'Petrol'
        };
        this.vehicleForm?.form.markAsPristine();
      },
      error: err => (this.error = this.api.getErrorMessage(err))
    });
  }

  saveVehicle(ngForm: NgForm): void {
    this.submitted = true;
    this.message = '';
    this.error = '';

    if (ngForm.invalid || !this.form.customerId || !this.form.registrationNumber.trim() || !this.form.make.trim() || !this.form.model.trim()) {
      this.error = 'Please fix the highlighted validation errors before saving.';
      return;
    }

    const payload: VehicleRequest = {
      customerId: Number(this.form.customerId),
      registrationNumber: this.form.registrationNumber.trim().toUpperCase(),
      make: this.form.make.trim(),
      model: this.form.model.trim(),
      year: Number(this.form.year),
      fuelType: this.form.fuelType || null
    };

    this.submitting = true;
    const isEdit = this.editingId !== null;
    const request = isEdit
      ? this.api.updateVehicle(this.editingId!, payload)
      : this.api.createVehicle(payload);

    request
      .pipe(finalize(() => (this.submitting = false)))
      .subscribe({
        next: () => {
          this.message = isEdit ? 'Vehicle updated!' : 'Vehicle added!';
          this.resetForm(ngForm, isEdit);
          this.loadData();
        },
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  deleteVehicle(id: number): void {
    if (!confirm('Delete this vehicle?')) return;
    this.message = '';
    this.error = '';
    this.deletingId = id;

    this.api.deleteVehicle(id)
      .pipe(finalize(() => (this.deletingId = null)))
      .subscribe({
        next: () => {
          this.message = 'Vehicle deleted.';
          if (this.editingId === id) {
            this.resetForm(this.vehicleForm, true);
          }
          this.loadData();
        },
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  resetForm(ngForm?: NgForm, navigateBack = false): void {
    const defaults = {
      customerId: '',
      registrationNumber: '',
      make: '',
      model: '',
      year: new Date().getFullYear(),
      fuelType: 'Petrol'
    };
    this.editingId = null;
    this.submitted = false;
    this.form = { ...defaults };
    ngForm?.resetForm(defaults);
    if (navigateBack) {
      this.router.navigate(['/vehicles']);
    }
  }
}

import { Component, OnInit, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize, forkJoin } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { BookingRequest, ServiceBooking, Vehicle } from '../../models/models';
import { HasUnsavedChanges } from '../../guards/unsaved-changes.guard';

@Component({
  selector: 'app-bookings',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './bookings.component.html'
})
export class BookingsComponent implements OnInit, HasUnsavedChanges {
  @ViewChild('bookingForm') bookingForm?: NgForm;

  bookings: ServiceBooking[] = [];
  vehicles: Vehicle[] = [];
  statuses = ['OPEN', 'IN_PROGRESS', 'ON_HOLD', 'COMPLETED', 'DELIVERED', 'CANCELLED'];
  searchTerm = '';
  statusFilter = '';

  form = {
    bookingNumber: '',
    vehicleId: '',
    bookingDate: new Date().toISOString().slice(0, 10),
    description: ''
  };
  editingId: number | null = null;
  loading = false;
  submitting = false;
  deletingId: number | null = null;
  updatingStatusId: number | null = null;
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
          this.error = 'Invalid booking ID in route.';
          return;
        }
        this.loadBookingForEdit(id);
      } else {
        this.editingId = null;
      }
    });
  }

  hasUnsavedChanges(): boolean {
    return !!this.bookingForm?.dirty && !this.submitting;
  }

  get filteredBookings(): ServiceBooking[] {
    const q = this.searchTerm.trim().toLowerCase();
    return this.bookings.filter(b => {
      const matchesStatus = !this.statusFilter || b.bookingStatus === this.statusFilter;
      const matchesQuery = !q ||
        b.bookingNumber.toLowerCase().includes(q) ||
        (b.vehicle?.registrationNumber || '').toLowerCase().includes(q) ||
        (b.vehicle?.make || '').toLowerCase().includes(q) ||
        (b.vehicle?.model || '').toLowerCase().includes(q) ||
        (b.description || '').toLowerCase().includes(q);
      return matchesStatus && matchesQuery;
    });
  }

  loadData(): void {
    this.loading = true;
    forkJoin({
      bookings: this.api.getBookings(),
      vehicles: this.api.getVehicles()
    })
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: ({ bookings, vehicles }) => {
          this.bookings = bookings;
          this.vehicles = vehicles;
        },
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  private loadBookingForEdit(id: number): void {
    this.error = '';
    this.api.getBooking(id).subscribe({
      next: b => {
        if (b.bookingStatus === 'DELIVERED' || b.bookingStatus === 'CANCELLED') {
          this.error = 'Delivered or cancelled bookings cannot be edited.';
          this.router.navigate(['/bookings']);
          return;
        }
        this.editingId = b.bookingId!;
        this.form = {
          bookingNumber: b.bookingNumber,
          vehicleId: String(b.vehicle?.vehicleId || ''),
          bookingDate: b.bookingDate,
          description: b.description || ''
        };
        this.bookingForm?.form.markAsPristine();
      },
      error: err => (this.error = this.api.getErrorMessage(err))
    });
  }

  saveBooking(ngForm: NgForm): void {
    this.submitted = true;
    this.message = '';
    this.error = '';

    const bookingNumber = this.form.bookingNumber.trim();
    if (ngForm.invalid || !bookingNumber || !this.form.vehicleId || !this.form.bookingDate) {
      this.error = 'Please fix the highlighted validation errors before saving.';
      return;
    }

    const payload: BookingRequest = {
      bookingNumber,
      vehicleId: Number(this.form.vehicleId),
      bookingDate: this.form.bookingDate,
      description: this.form.description.trim() || null
    };

    this.submitting = true;
    const isEdit = this.editingId !== null;
    const request = isEdit
      ? this.api.updateBooking(this.editingId!, payload)
      : this.api.createBooking(payload);

    request
      .pipe(finalize(() => (this.submitting = false)))
      .subscribe({
        next: () => {
          this.message = isEdit ? 'Booking updated!' : 'Booking created!';
          this.resetForm(ngForm, isEdit);
          this.loadData();
        },
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  changeStatus(id: number, newStatus: string): void {
    if (!newStatus) return;
    this.message = '';
    this.error = '';
    this.updatingStatusId = id;

    this.api.updateBookingStatus(id, newStatus)
      .pipe(finalize(() => (this.updatingStatusId = null)))
      .subscribe({
        next: () => {
          this.message = `Status changed to ${newStatus}`;
          this.loadData();
        },
        error: err => {
          this.error = this.api.getErrorMessage(err);
          this.loadData();
        }
      });
  }

  deleteBooking(id: number): void {
    if (!confirm('Delete this booking?')) return;
    this.message = '';
    this.error = '';
    this.deletingId = id;

    this.api.deleteBooking(id)
      .pipe(finalize(() => (this.deletingId = null)))
      .subscribe({
        next: () => {
          this.message = 'Booking deleted.';
          if (this.editingId === id) {
            this.resetForm(this.bookingForm, true);
          }
          this.loadData();
        },
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  resetForm(ngForm?: NgForm, navigateBack = false): void {
    const defaults = {
      bookingNumber: '',
      vehicleId: '',
      bookingDate: new Date().toISOString().slice(0, 10),
      description: ''
    };
    this.editingId = null;
    this.submitted = false;
    this.form = { ...defaults };
    ngForm?.resetForm(defaults);
    if (navigateBack) {
      this.router.navigate(['/bookings']);
    }
  }
}

import { Component, OnInit, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize, forkJoin } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { JobCard, JobCardRequest, ServiceBooking, Technician } from '../../models/models';
import { HasUnsavedChanges } from '../../guards/unsaved-changes.guard';

@Component({
  selector: 'app-job-cards',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './job-cards.component.html'
})
export class JobCardsComponent implements OnInit, HasUnsavedChanges {
  @ViewChild('jobCardForm') jobCardForm?: NgForm;

  jobCards: JobCard[] = [];
  bookings: ServiceBooking[] = [];
  technicians: Technician[] = [];
  statuses = ['OPEN', 'IN_PROGRESS', 'ON_HOLD', 'COMPLETED', 'DELIVERED', 'CANCELLED'];
  searchTerm = '';
  statusFilter = '';

  form = {
    bookingId: '',
    technicianId: '',
    openedDate: new Date().toISOString().slice(0, 10),
    promisedDate: '',
    labourEstimate: 1000,
    jobStatus: 'IN_PROGRESS',
    completionNotes: ''
  };
  editingId: number | null = null;
  editingBookingLabel = '';
  editingTechnicianId: string | null = null;
  loading = false;
  submitting = false;
  exporting = false;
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
          this.error = 'Invalid job card ID in route.';
          return;
        }
        this.loadJobCardForEdit(id);
      } else {
        this.editingId = null;
        this.editingBookingLabel = '';
        this.editingTechnicianId = null;
      }
    });
  }

  hasUnsavedChanges(): boolean {
    return !!this.jobCardForm?.dirty && !this.submitting;
  }

  get filteredJobCards(): JobCard[] {
    const q = this.searchTerm.trim().toLowerCase();
    return this.jobCards.filter(jc => {
      const matchesStatus = !this.statusFilter || jc.jobStatus === this.statusFilter;
      const matchesQuery = !q ||
        `jc-${jc.jobCardId}`.includes(q) ||
        (jc.booking?.bookingNumber || '').toLowerCase().includes(q) ||
        (jc.booking?.vehicle?.registrationNumber || '').toLowerCase().includes(q) ||
        (jc.technician?.fullName || '').toLowerCase().includes(q) ||
        (jc.technician?.technicianCode || '').toLowerCase().includes(q);
      return matchesStatus && matchesQuery;
    });
  }

  get promisedDateInvalid(): boolean {
    return !!this.form.promisedDate && !!this.form.openedDate && this.form.promisedDate < this.form.openedDate;
  }

  loadData(): void {
    this.loading = true;
    forkJoin({
      jobCards: this.api.getJobCards(),
      bookings: this.api.getBookings(),
      technicians: this.api.getTechnicians()
    })
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: ({ jobCards, bookings, technicians }) => {
          this.jobCards = jobCards;
          this.bookings = bookings;
          this.technicians = technicians;
        },
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  private loadJobCardForEdit(id: number): void {
    this.error = '';
    this.api.getJobCard(id).subscribe({
      next: jc => {
        if (jc.jobStatus === 'DELIVERED' || jc.jobStatus === 'CANCELLED') {
          this.error = 'Delivered or cancelled job cards cannot be edited.';
          this.router.navigate(['/job-cards']);
          return;
        }
        this.editingId = jc.jobCardId!;
        const bookingNumber = jc.booking?.bookingNumber || `#${jc.booking?.bookingId}`;
        const regNo = jc.booking?.vehicle?.registrationNumber;
        this.editingBookingLabel = regNo ? `${bookingNumber} - ${regNo}` : bookingNumber;
        this.editingTechnicianId = jc.technician?.technicianId ? String(jc.technician.technicianId) : null;
        this.form = {
          bookingId: String(jc.booking?.bookingId || ''),
          technicianId: String(jc.technician?.technicianId || ''),
          openedDate: jc.openedDate,
          promisedDate: jc.promisedDate || '',
          labourEstimate: jc.labourEstimate,
          jobStatus: jc.jobStatus,
          completionNotes: jc.completionNotes || ''
        };
        this.jobCardForm?.form.markAsPristine();
      },
      error: err => (this.error = this.api.getErrorMessage(err))
    });
  }

  // Only show active bookings that do not already have a job card (1-to-1 rule in backend).
  get availableBookings(): ServiceBooking[] {
    const usedIds = this.jobCards.map(jc => jc.booking?.bookingId);
    const closedStatuses = ['CANCELLED', 'COMPLETED', 'DELIVERED'];
    return this.bookings.filter(
      b => !usedIds.includes(b.bookingId) && !closedStatuses.includes(b.bookingStatus)
    );
  }

  saveJobCard(ngForm: NgForm): void {
    this.submitted = true;
    this.message = '';
    this.error = '';

    if (ngForm.invalid || !this.form.bookingId || !this.form.technicianId || this.promisedDateInvalid) {
      this.error = this.promisedDateInvalid
        ? 'Promised date cannot be before opened date.'
        : 'Please fix the highlighted validation errors before saving.';
      return;
    }

    const payload: JobCardRequest = {
      bookingId: Number(this.form.bookingId),
      technicianId: Number(this.form.technicianId),
      openedDate: this.form.openedDate,
      promisedDate: this.form.promisedDate || null,
      labourEstimate: Number(this.form.labourEstimate),
      jobStatus: this.form.jobStatus,
      completionNotes: this.form.completionNotes?.trim() || null
    };

    this.submitting = true;
    const isEdit = this.editingId !== null;
    const request = isEdit
      ? this.api.updateJobCard(this.editingId!, payload)
      : this.api.createJobCard(payload);

    request
      .pipe(finalize(() => (this.submitting = false)))
      .subscribe({
        next: () => {
          this.message = isEdit ? 'Job card updated!' : 'Job card created!';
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

    this.api.updateJobCardStatus(id, newStatus)
      .pipe(finalize(() => (this.updatingStatusId = null)))
      .subscribe({
        next: () => {
          this.message = `Job card status changed to ${newStatus}`;
          this.loadData();
        },
        error: err => {
          this.error = this.api.getErrorMessage(err);
          this.loadData();
        }
      });
  }

  exportCsv(): void {
    this.exporting = true;
    this.error = '';
    this.api.exportJobCardsCsv()
      .pipe(finalize(() => (this.exporting = false)))
      .subscribe({
        next: blob => {
          const url = URL.createObjectURL(blob);
          const a = document.createElement('a');
          a.href = url;
          a.download = 'job-cards.csv';
          document.body.appendChild(a);
          a.click();
          a.remove();
          setTimeout(() => URL.revokeObjectURL(url), 1000);
          this.message = 'Downloaded job-cards.csv.';
        },
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  resetForm(ngForm?: NgForm, navigateBack = false): void {
    const defaults = {
      bookingId: '',
      technicianId: '',
      openedDate: new Date().toISOString().slice(0, 10),
      promisedDate: '',
      labourEstimate: 1000,
      jobStatus: 'IN_PROGRESS',
      completionNotes: ''
    };
    this.editingId = null;
    this.editingBookingLabel = '';
    this.editingTechnicianId = null;
    this.submitted = false;
    this.form = { ...defaults };
    ngForm?.resetForm(defaults);
    if (navigateBack) {
      this.router.navigate(['/job-cards']);
    }
  }
}

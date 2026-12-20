import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../services/api.service';
import { JobCard, ServiceBooking, Technician } from '../../models/models';

@Component({
  selector: 'app-job-cards',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './job-cards.component.html'
})
export class JobCardsComponent implements OnInit {
  jobCards: JobCard[] = [];
  bookings: ServiceBooking[] = [];
  technicians: Technician[] = [];
  statuses = ['OPEN', 'IN_PROGRESS', 'ON_HOLD', 'COMPLETED', 'DELIVERED', 'CANCELLED'];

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
  message = '';
  error = '';

  constructor(private api: ApiService) {}

  ngOnInit(): void {
    this.loadData();
  }

  loadData(): void {
    this.api.getJobCards().subscribe({
      next: data => (this.jobCards = data),
      error: err => (this.error = this.api.getErrorMessage(err))
    });
    this.api.getBookings().subscribe({
      next: data => (this.bookings = data),
      error: err => (this.error = this.api.getErrorMessage(err))
    });
    this.api.getTechnicians().subscribe({
      next: data => (this.technicians = data),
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

  saveJobCard(): void {
    this.message = '';
    this.error = '';

    if (!this.form.bookingId) {
      this.error = 'Please select a service booking.';
      return;
    }
    if (!this.form.technicianId) {
      this.error = 'Please select a technician.';
      return;
    }
    if (this.form.promisedDate && this.form.promisedDate < this.form.openedDate) {
      this.error = 'Promised date cannot be before opened date.';
      return;
    }

    const payload = {
      bookingId: Number(this.form.bookingId),
      technicianId: Number(this.form.technicianId),
      openedDate: this.form.openedDate,
      promisedDate: this.form.promisedDate || null,
      labourEstimate: Number(this.form.labourEstimate),
      jobStatus: this.form.jobStatus,
      completionNotes: this.form.completionNotes?.trim() || null
    };

    const request = this.editingId
      ? this.api.updateJobCard(this.editingId, payload)
      : this.api.createJobCard(payload);

    request.subscribe({
      next: () => {
        this.message = this.editingId ? 'Job card updated!' : 'Job card created!';
        this.resetForm();
        this.loadData();
      },
      error: err => (this.error = this.api.getErrorMessage(err))
    });
  }

  editJobCard(jc: JobCard): void {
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
    this.message = '';
    this.error = '';
  }

  changeStatus(id: number, newStatus: string): void {
    if (!newStatus) return;
    this.message = '';
    this.error = '';

    this.api.updateJobCardStatus(id, newStatus).subscribe({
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

  resetForm(): void {
    this.editingId = null;
    this.editingBookingLabel = '';
    this.editingTechnicianId = null;
    this.form = {
      bookingId: '',
      technicianId: '',
      openedDate: new Date().toISOString().slice(0, 10),
      promisedDate: '',
      labourEstimate: 1000,
      jobStatus: 'IN_PROGRESS',
      completionNotes: ''
    };
  }
}

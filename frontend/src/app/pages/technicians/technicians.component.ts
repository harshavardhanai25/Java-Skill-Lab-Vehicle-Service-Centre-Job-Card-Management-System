import { Component, OnInit, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { Technician, TechnicianRequest } from '../../models/models';
import { HasUnsavedChanges } from '../../guards/unsaved-changes.guard';

@Component({
  selector: 'app-technicians',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './technicians.component.html'
})
export class TechniciansComponent implements OnInit, HasUnsavedChanges {
  @ViewChild('technicianForm') technicianForm?: NgForm;

  technicians: Technician[] = [];
  searchTerm = '';
  statusFilter = '';
  form: Technician = {
    technicianCode: '',
    fullName: '',
    skillArea: '',
    phone: '',
    availabilityStatus: 'AVAILABLE'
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
    this.loadTechnicians();
    this.route.paramMap.subscribe(params => {
      const idParam = params.get('id');
      if (idParam) {
        const id = Number(idParam);
        if (!Number.isInteger(id) || id <= 0) {
          this.error = 'Invalid technician ID in route.';
          return;
        }
        this.loadTechnicianForEdit(id);
      } else {
        this.editingId = null;
      }
    });
  }

  hasUnsavedChanges(): boolean {
    return !!this.technicianForm?.dirty && !this.submitting;
  }

  get filteredTechnicians(): Technician[] {
    const q = this.searchTerm.trim().toLowerCase();
    return this.technicians.filter(t => {
      const matchesStatus = !this.statusFilter || t.availabilityStatus === this.statusFilter;
      const matchesQuery = !q ||
        t.technicianCode.toLowerCase().includes(q) ||
        t.fullName.toLowerCase().includes(q) ||
        (t.skillArea || '').toLowerCase().includes(q) ||
        (t.phone || '').toLowerCase().includes(q);
      return matchesStatus && matchesQuery;
    });
  }

  loadTechnicians(): void {
    this.loading = true;
    this.api.getTechnicians()
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: data => (this.technicians = data),
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  private loadTechnicianForEdit(id: number): void {
    this.error = '';
    this.api.getTechnician(id).subscribe({
      next: t => {
        this.editingId = t.technicianId!;
        this.form = {
          technicianCode: t.technicianCode,
          fullName: t.fullName,
          skillArea: t.skillArea || '',
          phone: t.phone || '',
          availabilityStatus: t.availabilityStatus
        };
        this.technicianForm?.form.markAsPristine();
      },
      error: err => (this.error = this.api.getErrorMessage(err))
    });
  }

  saveTechnician(ngForm: NgForm): void {
    this.submitted = true;
    this.message = '';
    this.error = '';

    const technicianCode = this.form.technicianCode.trim().toUpperCase();
    const fullName = this.form.fullName.trim();
    if (ngForm.invalid || !technicianCode || !fullName) {
      this.error = 'Please fix the highlighted validation errors before saving.';
      return;
    }

    const payload: TechnicianRequest = {
      technicianCode,
      fullName,
      skillArea: this.form.skillArea?.trim() || null,
      phone: this.form.phone?.trim() || null,
      availabilityStatus: this.form.availabilityStatus
    };

    this.submitting = true;
    const isEdit = this.editingId !== null;
    const request = isEdit
      ? this.api.updateTechnician(this.editingId!, payload)
      : this.api.createTechnician(payload);

    request
      .pipe(finalize(() => (this.submitting = false)))
      .subscribe({
        next: () => {
          this.message = isEdit ? 'Technician updated!' : 'Technician added!';
          this.resetForm(ngForm, isEdit);
          this.loadTechnicians();
        },
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  deleteTechnician(id: number): void {
    if (!confirm('Delete this technician? Any DELIVERED or CANCELLED job cards will be kept as history.')) return;
    this.message = '';
    this.error = '';
    this.deletingId = id;

    this.api.deleteTechnician(id)
      .pipe(finalize(() => (this.deletingId = null)))
      .subscribe({
        next: () => {
          this.message = 'Technician deleted.';
          if (this.editingId === id) {
            this.resetForm(this.technicianForm, true);
          }
          this.loadTechnicians();
        },
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  resetForm(ngForm?: NgForm, navigateBack = false): void {
    const defaults: Technician = {
      technicianCode: '',
      fullName: '',
      skillArea: '',
      phone: '',
      availabilityStatus: 'AVAILABLE'
    };
    this.editingId = null;
    this.submitted = false;
    this.form = { ...defaults };
    ngForm?.resetForm(defaults);
    if (navigateBack) {
      this.router.navigate(['/technicians']);
    }
  }
}

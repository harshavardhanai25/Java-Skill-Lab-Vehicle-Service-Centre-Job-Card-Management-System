import { Component, OnInit, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { Customer, CustomerRequest } from '../../models/models';
import { HasUnsavedChanges } from '../../guards/unsaved-changes.guard';

@Component({
  selector: 'app-customers',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './customers.component.html'
})
export class CustomersComponent implements OnInit, HasUnsavedChanges {
  @ViewChild('customerForm') customerForm?: NgForm;

  customers: Customer[] = [];
  searchTerm = '';
  form: Customer = { fullName: '', phone: '', email: '', address: '' };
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
    this.loadCustomers();
    this.route.paramMap.subscribe(params => {
      const idParam = params.get('id');
      if (idParam) {
        const id = Number(idParam);
        if (!Number.isInteger(id) || id <= 0) {
          this.error = 'Invalid customer ID in route.';
          return;
        }
        this.loadCustomerForEdit(id);
      } else {
        this.editingId = null;
      }
    });
  }

  hasUnsavedChanges(): boolean {
    return !!this.customerForm?.dirty && !this.submitting;
  }

  get filteredCustomers(): Customer[] {
    const q = this.searchTerm.trim().toLowerCase();
    if (!q) return this.customers;
    return this.customers.filter(c =>
      c.fullName.toLowerCase().includes(q) ||
      c.phone.toLowerCase().includes(q) ||
      (c.email || '').toLowerCase().includes(q) ||
      (c.address || '').toLowerCase().includes(q)
    );
  }

  loadCustomers(): void {
    this.loading = true;
    this.api.getCustomers()
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: data => (this.customers = data),
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  private loadCustomerForEdit(id: number): void {
    this.loading = true;
    this.error = '';
    this.api.getCustomer(id)
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: customer => {
          this.editingId = customer.customerId!;
          this.form = {
            fullName: customer.fullName,
            phone: customer.phone,
            email: customer.email || '',
            address: customer.address || ''
          };
          this.customerForm?.form.markAsPristine();
        },
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  saveCustomer(ngForm: NgForm): void {
    this.submitted = true;
    this.message = '';
    this.error = '';

    const fullName = this.form.fullName.trim();
    const phone = this.form.phone.trim();
    if (ngForm.invalid || !fullName || !phone) {
      this.error = 'Please fix the highlighted validation errors before saving.';
      return;
    }

    const payload: CustomerRequest = {
      fullName,
      phone,
      email: this.form.email?.trim() || null,
      address: this.form.address?.trim() || null
    };

    this.submitting = true;
    const isEdit = this.editingId !== null;
    const request = isEdit
      ? this.api.updateCustomer(this.editingId!, payload)
      : this.api.createCustomer(payload);

    request
      .pipe(finalize(() => (this.submitting = false)))
      .subscribe({
        next: () => {
          this.message = isEdit ? 'Customer updated!' : 'Customer added!';
          this.resetForm(ngForm, isEdit);
          this.loadCustomers();
        },
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  deleteCustomer(id: number): void {
    if (!confirm('Delete this customer?')) return;
    this.message = '';
    this.error = '';
    this.deletingId = id;

    this.api.deleteCustomer(id)
      .pipe(finalize(() => (this.deletingId = null)))
      .subscribe({
        next: () => {
          this.message = 'Customer deleted.';
          if (this.editingId === id) {
            this.resetForm(this.customerForm, true);
          }
          this.loadCustomers();
        },
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  resetForm(ngForm?: NgForm, navigateBack = false): void {
    this.editingId = null;
    this.submitted = false;
    this.form = { fullName: '', phone: '', email: '', address: '' };
    ngForm?.resetForm({ fullName: '', phone: '', email: '', address: '' });
    if (navigateBack) {
      this.router.navigate(['/customers']);
    }
  }
}

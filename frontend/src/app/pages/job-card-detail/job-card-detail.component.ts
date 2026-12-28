import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { JobCard } from '../../models/models';

@Component({
  selector: 'app-job-card-detail',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './job-card-detail.component.html'
})
export class JobCardDetailComponent implements OnInit {
  jobCard: JobCard | null = null;
  loading = true;
  error = '';
  today = new Date().toISOString().slice(0, 10);

  constructor(private route: ActivatedRoute, private api: ApiService) {}

  ngOnInit(): void {
    this.route.paramMap.subscribe(params => {
      const id = Number(params.get('id'));
      if (!Number.isInteger(id) || id <= 0) {
        this.error = 'Invalid job card ID.';
        this.loading = false;
        return;
      }
      this.loadJobCard(id);
    });
  }

  loadJobCard(id: number): void {
    this.loading = true;
    this.error = '';
    this.api.getJobCard(id)
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: data => (this.jobCard = data),
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  get subtotal(): number {
    return Number(this.jobCard?.labourEstimate || 0);
  }

  get cgst(): number {
    return +(this.subtotal * 0.09).toFixed(2);
  }

  get sgst(): number {
    return +(this.subtotal * 0.09).toFixed(2);
  }

  get grandTotal(): number {
    return +(this.subtotal + this.cgst + this.sgst).toFixed(2);
  }

  printInvoice(): void {
    window.print();
  }
}

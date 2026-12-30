import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { DashboardSummary } from '../../models/models';

interface StatusBar {
  status: string;
  count: number;
  pct: number;
}

interface DonutSlice {
  status: string;
  label: string;
  count: number;
  color: string;
  dashArray: string;
  dashOffset: number;
}

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './home.component.html'
})
export class HomeComponent implements OnInit {
  summary: DashboardSummary | null = null;
  loading = true;
  exporting = false;
  error = '';

  readonly statusOrder = ['OPEN', 'IN_PROGRESS', 'ON_HOLD', 'COMPLETED', 'DELIVERED', 'CANCELLED'];
  readonly circumference = 2 * Math.PI * 52; // r = 52

  constructor(private api: ApiService) {}

  ngOnInit(): void {
    this.loadSummary();
  }

  loadSummary(): void {
    this.loading = true;
    this.error = '';

    this.api.getDashboardSummary()
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: data => (this.summary = data),
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }

  get jobCardBars(): StatusBar[] {
    const counts = this.summary?.jobCardStatusCounts || {};
    const maxVal = Math.max(1, ...this.statusOrder.map(s => counts[s] || 0));
    return this.statusOrder.map(status => ({
      status,
      count: counts[status] || 0,
      pct: Math.round(((counts[status] || 0) / maxVal) * 100)
    }));
  }

  get technicianTotal(): number {
    const counts = this.summary?.technicianStatusCounts || {};
    return (counts['AVAILABLE'] || 0) + (counts['BUSY'] || 0) + (counts['ON_LEAVE'] || 0);
  }

  get technicianSlices(): DonutSlice[] {
    const counts = this.summary?.technicianStatusCounts || {};
    const defs = [
      { status: 'AVAILABLE', label: 'Available', color: '#16a34a' },
      { status: 'BUSY', label: 'Busy', color: '#f59e0b' },
      { status: 'ON_LEAVE', label: 'On Leave', color: '#94a3b8' }
    ];
    const total = this.technicianTotal;
    let offset = 0;

    return defs.map(d => {
      const count = counts[d.status] || 0;
      const len = total > 0 ? (count / total) * this.circumference : 0;
      const slice: DonutSlice = {
        status: d.status,
        label: d.label,
        count,
        color: d.color,
        dashArray: `${len} ${this.circumference - len}`,
        dashOffset: -offset
      };
      offset += len;
      return slice;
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
        },
        error: err => (this.error = this.api.getErrorMessage(err))
      });
  }
}

import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="card not-found-card">
      <div class="not-found-code">404</div>
      <h1>Page Not Found</h1>
      <p class="subtitle">The route you opened does not exist in the Vehicle Service Centre app.</p>
      <a routerLink="/" class="btn btn-primary">Back to Dashboard</a>
    </div>
  `
})
export class NotFoundComponent {}

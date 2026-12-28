import { Routes } from '@angular/router';
import { HomeComponent } from './pages/home/home.component';
import { CustomersComponent } from './pages/customers/customers.component';
import { VehiclesComponent } from './pages/vehicles/vehicles.component';
import { TechniciansComponent } from './pages/technicians/technicians.component';
import { BookingsComponent } from './pages/bookings/bookings.component';
import { JobCardsComponent } from './pages/job-cards/job-cards.component';
import { JobCardDetailComponent } from './pages/job-card-detail/job-card-detail.component';
import { NotFoundComponent } from './pages/not-found/not-found.component';
import { unsavedChangesGuard } from './guards/unsaved-changes.guard';

// Route table with list routes, parameterized edit/detail routes, unsaved-changes guard, and 404 fallback.
export const routes: Routes = [
  { path: '', component: HomeComponent },
  { path: 'customers', component: CustomersComponent, canDeactivate: [unsavedChangesGuard] },
  { path: 'customers/edit/:id', component: CustomersComponent, canDeactivate: [unsavedChangesGuard] },
  { path: 'vehicles', component: VehiclesComponent, canDeactivate: [unsavedChangesGuard] },
  { path: 'vehicles/edit/:id', component: VehiclesComponent, canDeactivate: [unsavedChangesGuard] },
  { path: 'technicians', component: TechniciansComponent, canDeactivate: [unsavedChangesGuard] },
  { path: 'technicians/edit/:id', component: TechniciansComponent, canDeactivate: [unsavedChangesGuard] },
  { path: 'bookings', component: BookingsComponent, canDeactivate: [unsavedChangesGuard] },
  { path: 'bookings/edit/:id', component: BookingsComponent, canDeactivate: [unsavedChangesGuard] },
  { path: 'job-cards', component: JobCardsComponent, canDeactivate: [unsavedChangesGuard] },
  { path: 'job-cards/edit/:id', component: JobCardsComponent, canDeactivate: [unsavedChangesGuard] },
  { path: 'job-cards/:id', component: JobCardDetailComponent },
  { path: '**', component: NotFoundComponent }
];

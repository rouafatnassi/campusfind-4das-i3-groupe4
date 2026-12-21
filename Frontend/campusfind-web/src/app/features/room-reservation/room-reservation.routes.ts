import { Routes } from '@angular/router';

/** Routes de Room Reservation (MS2), chargees a la demande sous /app/reservations. */
export default [
  { path: '', pathMatch: 'full', redirectTo: 'salles' },
  { path: 'salles', title: "Salles d'étude · CampusFind", loadComponent: () => import('./salles.page').then(m => m.SallesPage) },
  { path: 'salles/:id', title: 'Détail de la salle · CampusFind', loadComponent: () => import('./salle-detail.page').then(m => m.SalleDetailPage) },
  { path: 'reserver', title: 'Réserver une salle · CampusFind', loadComponent: () => import('./reservation-form.page').then(m => m.ReservationFormPage) },
  { path: 'miennes', title: 'Mes réservations · CampusFind', loadComponent: () => import('./mes-reservations.page').then(m => m.MesReservationsPage) }
] satisfies Routes;

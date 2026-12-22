import { Routes } from '@angular/router';

/** Routes du Notification Service (MS7), chargees a la demande sous /app/notifications. */
export default [
  { path: '', title: 'Notifications · CampusFind', loadComponent: () => import('./notifications.page').then(m => m.NotificationsPage) }
] satisfies Routes;

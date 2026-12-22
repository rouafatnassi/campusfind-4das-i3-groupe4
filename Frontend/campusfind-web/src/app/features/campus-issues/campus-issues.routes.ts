import { Routes } from '@angular/router';

/**
 * Routes de Signalements campus (MS6), chargées à la demande sous /app/signalements.
 */
export default [
  { path: '', pathMatch: 'full', redirectTo: 'liste' },
  {
    path: 'liste',
    title: 'Signalements · CampusFind',
    loadComponent: () => import('./pages/issues-list.page').then(m => m.IssuesListPage)
  },
  {
    path: 'nouveau',
    title: 'Signaler un problème · CampusFind',
    loadComponent: () => import('./pages/issue-form.page').then(m => m.IssueFormPage)
  },
  {
    path: ':id/modifier',
    title: 'Modifier le signalement · CampusFind',
    loadComponent: () => import('./pages/issue-form.page').then(m => m.IssueFormPage)
  },
  {
    path: ':id',
    title: 'Détail du signalement · CampusFind',
    loadComponent: () => import('./pages/issue-detail.page').then(m => m.IssueDetailPage)
  }
] satisfies Routes;

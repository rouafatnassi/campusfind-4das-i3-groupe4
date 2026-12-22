import { Routes } from '@angular/router';

/** Routes de Lost & Found (MS3), chargees a la demande sous /app/objets-perdus. */
export default [
  { path: '', pathMatch: 'full', redirectTo: 'annonces' },
  { path: 'annonces', title: 'Annonces · CampusFind', loadComponent: () => import('./annonces.page').then(m => m.AnnoncesPage) },
  { path: 'miennes', title: 'Mes déclarations · CampusFind', loadComponent: () => import('./mes-declarations.page').then(m => m.MesDeclarationsPage) },
  { path: 'publier', title: 'Publier une annonce · CampusFind', loadComponent: () => import('./annonce-form.page').then(m => m.AnnonceFormPage) },
  { path: ':id/messages', title: 'Messages de l’annonce · CampusFind', loadComponent: () => import('./messages.page').then(m => m.MessagesPage) },
  { path: ':id', title: 'Détail de l’annonce · CampusFind', loadComponent: () => import('./annonce-detail.page').then(m => m.AnnonceDetailPage) }
] satisfies Routes;

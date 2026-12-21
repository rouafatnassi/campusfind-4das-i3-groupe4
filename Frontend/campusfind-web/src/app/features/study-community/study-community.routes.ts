import { Routes } from '@angular/router';

/**
 * Routes de Study Community (MS5), chargees a la demande sous /app/communaute.
 * Ce fichier appartient a l'equipe MS5 : les autres equipes n'ont pas a le modifier.
 */
export default [
  { path: '', pathMatch: 'full', redirectTo: 'groupes' },
  { path: 'groupes', title: "Groupes d'étude · CampusFind", loadComponent: () => import('./pages/groupes.page').then(m => m.GroupesPage) },
  { path: 'groupes/:id', title: 'Groupe · CampusFind', loadComponent: () => import('./pages/groupe.page').then(m => m.GroupePage) },
  { path: 'seances', title: 'Mes séances · CampusFind', loadComponent: () => import('./pages/seances.page').then(m => m.SeancesPage) },
  { path: 'matieres', title: 'Matières · CampusFind', loadComponent: () => import('./pages/matieres.page').then(m => m.MatieresPage) }
] satisfies Routes;

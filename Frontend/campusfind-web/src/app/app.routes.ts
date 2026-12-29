import { Routes } from '@angular/router';
import { AccueilPage } from './pages/accueil.page';
import { ConnexionPage } from './pages/connexion.page';
import { AppShell } from './layout/app-shell';
import { adminGuard, connecteGuard } from './core/session';
import { InscriptionPage } from './pages/inscription.page';
import { TableauDeBordPage } from './pages/tableau-de-bord.page';

/**
 * Routes de l'application.
 *
 * Chaque microservice possede SON fichier de routes dans features/<service>/<service>.routes.ts
 * et n'est branche ici que par UNE ligne "loadChildren" (chargement a la demande).
 * Une equipe qui ajoute une page modifie son propre fichier : pas de conflit Git sur celui-ci.
 */
export const routes: Routes = [
  // ---------- Pages publiques ----------
  { path: '', component: AccueilPage, title: 'CampusFind · Tout le campus au même endroit' },
  { path: 'connexion', component: ConnexionPage, title: 'Connexion · CampusFind' },
  { path: 'inscription', component: InscriptionPage, title: 'Inscription · CampusFind' },
  {
    path: 'admin', canActivate: [adminGuard],
    loadComponent: () => import('./features/admin/admin-shell').then(m => m.AdminShell),
    children: [
      { path: '', loadComponent: () => import('./features/admin/admin-accueil.page').then(m => m.AdminAccueilPage), title: 'Administration · CampusFind' },
      { path: 'utilisateurs', loadComponent: () => import('./features/admin/utilisateurs.page').then(m => m.UtilisateursPage), title: 'Utilisateurs · CampusFind' },
      { path: 'salles', loadComponent: () => import('./features/room-reservation/admin-salles.page').then(m => m.AdminSallesPage), title: 'Salles · CampusFind' }, // MS2
      { path: 'expression', loadComponent: () => import('./features/student-expression/admin-expression.page').then(m => m.AdminExpressionPage), title: 'Modération Expression · CampusFind' }
    ]
  },
  { path: 'kit-ui', loadComponent: () => import('./pages/kit-ui.page').then(m => m.KitUiPage), title: 'Kit UI · CampusFind' },

  // ---------- Application (etudiant connecte) ----------
  {
    path: 'app', component: AppShell, canActivate: [connecteGuard],
    children: [
      { path: '', component: TableauDeBordPage, title: 'Accueil · CampusFind' },

      { path: 'communaute', loadChildren: () => import('./features/study-community/study-community.routes') },   // MS5
      { path: 'reservations', loadChildren: () => import('./features/room-reservation/room-reservation.routes') }, // MS2
      { path: 'objets-perdus', loadChildren: () => import('./features/lost-found/lost-found.routes') },            // MS3
      { path: 'expression', loadChildren: () => import('./features/student-expression/student-expression.routes') }, // MS4
      { path: 'signalements', loadChildren: () => import('./features/campus-issues/campus-issues.routes') },      // MS6
      { path: 'notifications', loadChildren: () => import('./features/notifications/notifications.routes') },     // MS7

      { path: 'compte', loadComponent: () => import('./features/user-management/mon-compte.page').then(m => m.MonComptePage), title: 'Mon compte · CampusFind' }, // MS1

      // Services pas encore integres (MS1, MS4) : page "bientot disponible"
      { path: 'services/:code', loadComponent: () => import('./pages/service-a-venir.page').then(m => m.ServiceAVenirPage), title: 'Service · CampusFind' }
    ]
  },
  { path: '**', redirectTo: '' }
];

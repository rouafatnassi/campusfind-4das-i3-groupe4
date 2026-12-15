import { Routes } from '@angular/router';
import { AccueilPage } from './pages/accueil.page';
import { ConnexionPage } from './pages/connexion.page';
import { KitUiPage } from './pages/kit-ui.page';
import { AppShell } from './layout/app-shell';
import { connecteGuard } from './core/session';
import { TableauDeBordPage } from './pages/tableau-de-bord.page';
import { GroupesPage } from './pages/groupes.page';
import { GroupePage } from './pages/groupe.page';
import { SeancesPage } from './pages/seances.page';
import { MatieresPage } from './pages/matieres.page';
import { ServiceAVenirPage } from './pages/service-a-venir.page';

export const routes: Routes = [
  // ---------- Pages publiques ----------
  { path: '', component: AccueilPage, title: 'CampusFind · Tout le campus au même endroit' },
  { path: 'connexion', component: ConnexionPage, title: 'Connexion · CampusFind' },
  { path: 'kit-ui', component: KitUiPage, title: 'Kit UI · CampusFind' },

  // ---------- Application (etudiant connecte) ----------
  {
    path: 'app', component: AppShell, canActivate: [connecteGuard],
    children: [
      { path: '', component: TableauDeBordPage, title: 'Accueil · CampusFind' },

      // MS5 · Study Community
      { path: 'communaute', pathMatch: 'full', redirectTo: 'communaute/groupes' },
      { path: 'communaute/groupes', component: GroupesPage, title: "Groupes d'étude · CampusFind" },
      { path: 'communaute/groupes/:id', component: GroupePage, title: 'Groupe · CampusFind' },
      { path: 'communaute/seances', component: SeancesPage, title: 'Mes séances · CampusFind' },
      { path: 'communaute/matieres', component: MatieresPage, title: 'Matières · CampusFind' },

      // Autres microservices : chaque equipe remplace cette route par ses pages
      { path: 'services/:code', component: ServiceAVenirPage, title: 'Service · CampusFind' }
    ]
  },
  { path: '**', redirectTo: '' }
];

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
import { AnnoncesPage } from './features/lost-found/annonces.page';
import { AnnonceFormPage } from './features/lost-found/annonce-form.page';
import { AnnonceDetailPage } from './features/lost-found/annonce-detail.page';
import { MessagesPage } from './features/lost-found/messages.page';
import { MesDeclarationsPage } from './features/lost-found/mes-declarations.page';
import { SallesPage } from './features/room-reservation/salles.page';
import { SalleDetailPage } from './features/room-reservation/salle-detail.page';
import { ReservationFormPage } from './features/room-reservation/reservation-form.page';
import { MesReservationsPage } from './features/room-reservation/mes-reservations.page';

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

      // MS3 · Objets perdus et trouvés (module isolé)
      { path: 'objets-perdus', pathMatch: 'full', redirectTo: 'objets-perdus/annonces' },
      { path: 'objets-perdus/annonces', component: AnnoncesPage, title: 'Annonces · CampusFind' },
      { path: 'objets-perdus/miennes', component: MesDeclarationsPage, title: 'Mes déclarations · CampusFind' },
      { path: 'objets-perdus/publier', component: AnnonceFormPage, title: 'Publier une annonce · CampusFind' },
      { path: 'objets-perdus/:id/messages', component: MessagesPage, title: 'Messages de l’annonce · CampusFind' },
      { path: 'objets-perdus/:id', component: AnnonceDetailPage, title: 'Détail de l’annonce · CampusFind' },

      // MS2 · Réservation d'espaces (module isolé)
      { path: 'reservations', pathMatch: 'full', redirectTo: 'reservations/salles' },
      { path: 'reservations/salles', component: SallesPage, title: "Salles d'étude · CampusFind" },
      { path: 'reservations/salles/:id', component: SalleDetailPage, title: 'Détail de la salle · CampusFind' },
      { path: 'reservations/reserver', component: ReservationFormPage, title: 'Réserver une salle · CampusFind' },
      { path: 'reservations/miennes', component: MesReservationsPage, title: 'Mes réservations · CampusFind' },

      // Autres microservices : chaque équipe garde sa route provisoire
      { path: 'services/:code', component: ServiceAVenirPage, title: 'Service · CampusFind' }
    ]
  },
  { path: '**', redirectTo: '' }
];

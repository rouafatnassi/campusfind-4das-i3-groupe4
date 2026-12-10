import { Routes } from '@angular/router';
import { TableauDeBordPage } from './pages/tableau-de-bord.page';
import { GroupesPage } from './pages/groupes.page';
import { GroupePage } from './pages/groupe.page';
import { SeancesPage } from './pages/seances.page';
import { MatieresPage } from './pages/matieres.page';
import { OpenFeignPage } from './pages/openfeign.page';
import { RabbitPage } from './pages/rabbitmq.page';

export const routes: Routes = [
  { path: '', component: TableauDeBordPage, title: 'Tableau de bord · CampusFind' },
  { path: 'groupes', component: GroupesPage, title: "Groupes d'étude · CampusFind" },
  { path: 'groupes/:id', component: GroupePage, title: 'Groupe · CampusFind' },
  { path: 'seances', component: SeancesPage, title: 'Mes séances · CampusFind' },
  { path: 'matieres', component: MatieresPage, title: 'Matières · CampusFind' },
  { path: 'tests/openfeign', component: OpenFeignPage, title: 'Test OpenFeign · CampusFind' },
  { path: 'tests/rabbitmq', component: RabbitPage, title: 'Test RabbitMQ · CampusFind' },
  { path: '**', redirectTo: '' }
];

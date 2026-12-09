import { Routes } from '@angular/router';
import { HomePage } from './pages/home.page';
import { GroupsPage } from './pages/groups.page';
import { GroupPage } from './pages/group.page';
import { SessionsPage } from './pages/sessions.page';

export const routes: Routes = [
  { path: '', component: HomePage, title: 'Accueil · CampusFind' },
  { path: 'groupes', component: GroupsPage, title: 'Groupes · CampusFind' },
  { path: 'groupes/:id', component: GroupPage, title: 'Détails du groupe · CampusFind' },
  { path: 'seances', component: SessionsPage, title: 'Mes séances · CampusFind' },
  { path: '**', redirectTo: '' }
];

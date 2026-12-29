import { inject, provideAppInitializer } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter, withComponentInputBinding, withInMemoryScrolling } from '@angular/router';
import { AppComponent } from './app/app.component';
import { routes } from './app/app.routes';
import { erreursInterceptor } from './app/core/erreurs';
import { identiteInterceptor } from './app/core/identite.interceptor';
import { Annuaire } from './app/core/annuaire';
import { Session } from './app/core/session';
import { initAuth } from './app/core/auth';

initAuth().then(() => bootstrapApplication(AppComponent, {
  providers: [
    provideHttpClient(withInterceptors([identiteInterceptor, erreursInterceptor])),
    provideRouter(routes, withComponentInputBinding(),
        withInMemoryScrolling({ scrollPositionRestoration: 'top', anchorScrolling: 'enabled' })),
    // Annuaire des noms (MS1) pret des le demarrage : nomAffiche(id) l'utilise dans tous les modules
    provideAppInitializer(() => { inject(Annuaire); return inject(Session).charger(); })
  ]
})).catch(err => console.error(err));
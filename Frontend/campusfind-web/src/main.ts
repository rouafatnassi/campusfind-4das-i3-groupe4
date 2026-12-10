import { bootstrapApplication } from '@angular/platform-browser';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { AppComponent } from './app/app.component';
import { routes } from './app/app.routes';
import { journalInterceptor } from './app/core/journal';

bootstrapApplication(AppComponent, {
  providers: [
    provideHttpClient(withInterceptors([journalInterceptor])),
    provideRouter(routes, withComponentInputBinding())
  ]
}).catch(err => console.error(err));

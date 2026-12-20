import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Ui } from './core/ui';

/** Racine : pages (landing, connexion, application) + notifications et confirmations communes. */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet],
  template: `
    <router-outlet />

    <div class="toasts" aria-live="polite">
      @for (t of ui.toasts(); track t.id) { <div class="toast" [class.ko]="t.type === 'ko'">{{ t.texte }}</div> }
    </div>

    @if (ui.confirmation(); as c) {
      <div class="overlay" (click)="ui.repondre(false)">
        <div class="modal petit" role="alertdialog" (click)="$event.stopPropagation()">
          <div class="modal-corps">
            <p>{{ c.message }}</p>
            <div class="boutons">
              <button class="sec" (click)="ui.repondre(false)">Annuler</button>
              <button class="danger plein" (click)="ui.repondre(true)">{{ c.bouton }}</button>
            </div>
          </div>
        </div>
      </div>
    }
  `
})
export class AppComponent {
  ui = inject(Ui);
}

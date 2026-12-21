import { Component, input, output } from '@angular/core';

/** Fenetre modale simple : <app-modal [ouvert]="x()" titre="..." (fermer)="x.set(false)">...</app-modal> */
@Component({
  selector: 'app-modal',
  template: `
    @if (ouvert()) {
      <div class="overlay" (click)="fermer.emit()">
        <div class="modal" [class.large]="large()" (click)="$event.stopPropagation()" role="dialog">
          <header>
            <h3>{{ titre() }}</h3>
            <button class="icone" (click)="fermer.emit()" aria-label="Fermer">✕</button>
          </header>
          <div class="modal-corps"><ng-content /></div>
        </div>
      </div>
    }
  `
})
export class Modal {
  ouvert = input(false);
  titre = input('');
  large = input(false);
  fermer = output<void>();
}

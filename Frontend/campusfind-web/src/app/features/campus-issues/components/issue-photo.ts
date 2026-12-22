import { Component, effect, inject, input, output, signal } from '@angular/core';
import { CampusIssuesApi } from '../campus-issues.api';

@Component({
  selector: 'app-issue-photo',
  template: `
    @if (chargement()) {
      <small class="muet">Chargement…</small>
    } @else if (erreur()) {
      <small class="muet">Aperçu indisponible</small>
    } @else if (src()) {
      <img [src]="src()" [alt]="alt()" (click)="ouvrir.emit(src())" (error)="onImgError()" />
    }
  `,
  styles: [`
    :host { display: contents; }
    img { width: 100%; height: 100%; object-fit: cover; display: block; cursor: zoom-in; }
  `]
})
export class IssuePhotoView {
  private api = inject(CampusIssuesApi);

  url = input.required<string>();
  alt = input('Photo du signalement');
  ouvrir = output<string>();

  src = signal('');
  chargement = signal(false);
  erreur = signal(false);

  private requestSeq = 0;

  constructor() {
    effect(() => {
      const target = this.url();
      this.api.currentUserId();
      this.charger(target);
    });
  }

  onImgError() {
    this.erreur.set(true);
  }

  private charger(target: string) {
    const seq = ++this.requestSeq;
    this.erreur.set(false);
    this.src.set('');

    if (!target) {
      this.erreur.set(true);
      return;
    }

    if (!this.api.estPhotoLocale(target)) {
      this.src.set(target);
      return;
    }

    this.chargement.set(true);
    this.api.chargerPhotoBlob(target).subscribe({
      next: blob => {
        const reader = new FileReader();
        reader.onload = () => {
          if (seq !== this.requestSeq) return;
          this.chargement.set(false);
          this.src.set(typeof reader.result === 'string' ? reader.result : '');
        };
        reader.onerror = () => {
          if (seq !== this.requestSeq) return;
          this.chargement.set(false);
          this.erreur.set(true);
        };
        reader.readAsDataURL(blob);
      },
      error: () => {
        if (seq !== this.requestSeq) return;
        this.chargement.set(false);
        this.erreur.set(true);
      }
    });
  }
}

import { Injectable, signal } from '@angular/core';

export interface Toast { id: number; texte: string; type: 'ok' | 'ko'; }
export interface Confirmation { message: string; bouton: string; resolve: (ok: boolean) => void; }

/** Notifications (toasts) et boite de confirmation de l'application. */
@Injectable({ providedIn: 'root' })
export class Ui {
  readonly toasts = signal<Toast[]>([]);
  readonly confirmation = signal<Confirmation | null>(null);
  private seq = 0;

  toast(texte: string, type: 'ok' | 'ko' = 'ok') {
    const id = ++this.seq;
    this.toasts.update(t => [...t, { id, texte, type }]);
    setTimeout(() => this.toasts.update(t => t.filter(x => x.id !== id)), type === 'ok' ? 3000 : 6000);
  }

  confirmer(message: string, bouton = 'Confirmer'): Promise<boolean> {
    return new Promise(resolve => this.confirmation.set({ message, bouton, resolve }));
  }

  repondre(ok: boolean) {
    this.confirmation()?.resolve(ok);
    this.confirmation.set(null);
  }
}

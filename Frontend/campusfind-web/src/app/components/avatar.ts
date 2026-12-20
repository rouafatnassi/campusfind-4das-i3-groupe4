import { Component, computed, input } from '@angular/core';
import { initiales } from '../core/labels';

const COULEURS = ['#4f46e5', '#0891b2', '#16a34a', '#d97706', '#db2777', '#7c3aed', '#0d9488'];

@Component({
  selector: 'app-avatar',
  template: `<span class="avatar" [style.background]="fond()" [style.width.px]="taille()" [style.height.px]="taille()"
                   [style.font-size.px]="taille() * 0.4">{{ lettres() }}</span>`
})
export class Avatar {
  id = input.required<string>();
  taille = input(32);
  lettres = computed(() => initiales(this.id()));
  fond = computed(() => {
    let h = 0;
    for (const c of this.id()) h = (h * 31 + c.charCodeAt(0)) % 997;
    return COULEURS[h % COULEURS.length];
  });
}

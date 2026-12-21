import { Component, computed, input } from '@angular/core';
import { initiales, nomAffiche } from '../core/format';

const COULEURS = ['#4f46e5', '#0891b2', '#16a34a', '#d97706', '#db2777', '#7c3aed', '#0d9488'];

/** Avatar rond avec les initiales de l'etudiant. Usage : <app-avatar [id]="etudiantId" [taille]="36" /> */
@Component({
  selector: 'app-avatar',
  template: `<span class="avatar" [style.background]="fond()" [style.width.px]="taille()" [style.height.px]="taille()"
                   [style.font-size.px]="taille() * 0.4" [attr.title]="nom()">{{ lettres() }}</span>`
})
export class Avatar {
  id = input.required<string>();
  /** Nom a afficher ; par defaut le nom lu chez User Management (core/annuaire.ts). */
  nomComplet = input<string>('');
  taille = input(32);
  nom = computed(() => this.nomComplet() || nomAffiche(this.id()));
  lettres = computed(() => initiales(this.nom()));
  fond = computed(() => {
    let h = 0;
    for (const c of this.id()) h = (h * 31 + c.charCodeAt(0)) % 997;
    return COULEURS[h % COULEURS.length];
  });
}

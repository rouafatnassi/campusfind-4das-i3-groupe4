import { Component, computed, input } from '@angular/core';
import { libelle, ton } from '../study-community.labels';

/** Badge colore pour une valeur d'enumeration (statut, role, mode...). */
@Component({
  selector: 'app-badge',
  template: `<span class="badge" [class]="'badge ' + couleur()">{{ texte() }}</span>`
})
export class Badge {
  valeur = input<string | null | undefined>('');
  texte = computed(() => libelle(this.valeur()));
  couleur = computed(() => ton(this.valeur()));
}

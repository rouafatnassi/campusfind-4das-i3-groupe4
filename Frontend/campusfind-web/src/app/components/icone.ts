import { Component, computed, input } from '@angular/core';

/** Icones au trait (24x24, 2px), coherentes dans toute l'application. Usage : <app-icone nom="livre" /> */
const ICONES: Record<string, string> = {
  livre: 'M4 5.5A2.5 2.5 0 0 1 6.5 3H20v15H6.5A2.5 2.5 0 0 0 4 20.5zM4 20.5A2.5 2.5 0 0 0 6.5 23H20v-5',
  porte: 'M5 21V4a1 1 0 0 1 1-1h12a1 1 0 0 1 1 1v17M3 21h18M15 12h.01',
  loupe: 'M11 18a7 7 0 1 0 0-14 7 7 0 0 0 0 14zM21 21l-5-5',
  megaphone: 'M3 11v2a1 1 0 0 0 1 1h2l5 4V6L6 10H4a1 1 0 0 0-1 1zM15.5 8.5a5 5 0 0 1 0 7M18.5 5.5a9 9 0 0 1 0 13',
  alerte: 'M12 3 2 20h20L12 3zM12 10v4M12 17h.01',
  cloche: 'M18 16V11a6 6 0 1 0-12 0v5l-2 2h16l-2-2zM10 21h4',
  utilisateur: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4 21a8 8 0 0 1 16 0',
  maison: 'M3 11 12 4l9 7M5 10v10h14V10',
  sortie: 'M15 4h4a1 1 0 0 1 1 1v14a1 1 0 0 1-1 1h-4M10 17l5-5-5-5M15 12H3',
  menu: 'M4 6h16M4 12h16M4 18h16',
  plus: 'M12 5v14M5 12h14',
  calendrier: 'M4 6a1 1 0 0 1 1-1h14a1 1 0 0 1 1 1v14H4zM4 10h16M8 3v4M16 3v4',
  groupe: 'M9 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7zM2.5 20a6.5 6.5 0 0 1 13 0M16 4.5a3.5 3.5 0 0 1 0 6.5M18 14a6.5 6.5 0 0 1 3.5 6'
};

@Component({
  selector: 'app-icone',
  template: `<svg [attr.width]="taille()" [attr.height]="taille()" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                  stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path [attr.d]="chemin()" /></svg>`,
  styles: [':host { display: inline-flex; flex-shrink: 0; }']
})
export class Icone {
  nom = input.required<string>();
  taille = input(20);
  chemin = computed(() => ICONES[this.nom()] ?? '');
}

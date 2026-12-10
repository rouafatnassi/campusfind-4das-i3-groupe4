import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api, Verification, dansJours, versJava } from '../core/api';

/** Test de la communication synchrone (atelier 3 - OpenFeign). */
@Component({
  selector: 'app-openfeign',
  imports: [FormsModule],
  template: `
    <div class="entete">
      <div>
        <h1>Communication synchrone · OpenFeign</h1>
        <p class="muet">Study Community appelle <b>user-management-service</b> puis <b>room-reservation-service</b>
          par leur nom Eureka, sans URL en dur. En attendant les vrais services, ils sont simulés par
          <code>Backend/mock-s6</code> (<code>npm start</code>).</p>
      </div>
    </div>

    <div class="colonnes">
      <section class="carte">
        <h2>Vérifier un étudiant et une salle</h2>
        <form (ngSubmit)="verifier()">
          <label class="champ">Étudiant (MS1) <input name="e" [(ngModel)]="f.etudiantId"></label>
          <label class="champ">Salle (MS2) <input name="s" type="number" [(ngModel)]="f.salleId"></label>
          <div class="deux">
            <label class="champ">Début <input name="d" type="datetime-local" [(ngModel)]="f.debut"></label>
            <label class="champ">Fin <input name="fi" type="datetime-local" [(ngModel)]="f.fin"></label>
          </div>
          <button type="submit">Lancer les 2 appels Feign</button>
        </form>
        @if (resultat(); as r) {
          <div class="resultat" [class.ko]="!r.salleDisponible">
            <b>{{ r.message }}</b><br>
            Étudiant : {{ r.nomEtudiant }} ({{ r.etudiantId }}) · Salle {{ r.salleId }}
          </div>
        }
      </section>

      <section class="carte">
        <h2>Cas à tester</h2>
        <table>
          <thead><tr><th>Scénario</th><th>Valeurs</th><th>Attendu</th></tr></thead>
          <tbody>
            <tr><td>Salle libre</td><td>roua.fatnassi · 10</td><td>200, disponible</td></tr>
            <tr><td>Salle occupée</td><td>roua.fatnassi · 20</td><td>200, non disponible</td></tr>
            <tr><td>Étudiant inconnu</td><td>inconnu · 10</td><td>404</td></tr>
            <tr><td>Salle inconnue</td><td>roua.fatnassi · 99</td><td>404</td></tr>
            <tr><td>Mock arrêté (attendre 30 s)</td><td>roua.fatnassi · 10</td><td>503</td></tr>
          </tbody>
        </table>
        <p class="aide">OpenFeign est aussi utilisé dans l'application : quand on planifie une séance en présentiel
          (réservation de la salle) et quand on clique sur « Profil » dans l'onglet Membres d'un groupe.
          Le code HTTP de chaque appel s'affiche dans la Console API.</p>
      </section>
    </div>
  `
})
export class OpenFeignPage {
  private api = inject(Api);
  resultat = signal<Verification | null>(null);
  f = { etudiantId: 'roua.fatnassi', salleId: 10, debut: dansJours(1, 10), fin: dansJours(1, 12) };

  verifier() {
    this.resultat.set(null);
    this.api.verifier(this.f.etudiantId, this.f.salleId, versJava(this.f.debut), versJava(this.f.fin))
      .subscribe({ next: r => this.resultat.set(r), error: () => {} });
  }
}

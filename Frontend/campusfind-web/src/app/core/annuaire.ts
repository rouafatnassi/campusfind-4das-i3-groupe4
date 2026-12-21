import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpContext } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { SANS_TOAST } from './erreurs';

/**
 * Annuaire des etudiants : noms REELS lus chez MS1 User Management.
 *
 * Le navigateur ne peut pas appeler MS1 (role Keycloak ADMIN obligatoire) : il passe par
 * Study Community, qui appelle MS1 par OpenFeign avec son propre jeton
 *   GET /api/community/students/{id}      -> connexion
 *   GET /api/community/students?ids=1,2,3 -> noms affiches partout (groupes, messages, seances...)
 *
 * Utilisation dans n'importe quel service : nomAffiche(id) (core/format.ts).
 * Le premier affichage montre "Etudiant n°2", puis le vrai nom des que MS1 a repondu.
 */
export interface Etudiant { id: string; nom: string; }

const NOM_PAR_DEFAUT = (id: string) => `Étudiant n°${id}`;
const noms = signal<Record<string, string>>({});
let demandeur: ((id: string) => void) | null = null;

/** Nom d'un etudiant (lecture d'un signal : la page se met a jour quand le nom arrive). */
export function nomEtudiant(id: string): string {
  const connu = noms()[id];
  if (connu) return connu;
  demandeur?.(id);
  return NOM_PAR_DEFAUT(id);
}

/** Memorise un nom deja connu (ex. etudiant connecte). */
export function retenirNom(id: string, nom: string) {
  if (id && nom && nom !== NOM_PAR_DEFAUT(id) && noms()[id] !== nom) noms.update(m => ({ ...m, [id]: nom }));
}

@Injectable({ providedIn: 'root' })
export class Annuaire {
  private http = inject(HttpClient);
  private readonly url = '/api/community/students';
  private dejaDemandes = new Set<string>();
  private enAttente = new Set<string>();
  private planifie = false;

  constructor() {
    demandeur = id => this.demander(id);
  }

  /** Connexion : verifie que l'etudiant existe dans User Management (404 sinon). */
  verifier(id: string): Observable<Etudiant> {
    return this.http.get<Etudiant>(`${this.url}/${encodeURIComponent(id)}`, { context: this.sansToast() })
      .pipe(tap(e => retenirNom(e.id, e.nom)));
  }

  /** Regroupe les ids demandes pendant un meme affichage en UN seul appel. */
  private demander(id: string) {
    if (!/^\d+$/.test(id) || this.dejaDemandes.has(id)) return;
    this.dejaDemandes.add(id);
    this.enAttente.add(id);
    if (!this.planifie) {
      this.planifie = true;
      setTimeout(() => this.envoyer(), 0);
    }
  }

  private envoyer() {
    this.planifie = false;
    const ids = [...this.enAttente];
    this.enAttente.clear();
    if (!ids.length) return;
    this.http.get<Etudiant[]>(this.url, { params: { ids: ids.join(',') }, context: this.sansToast() }).subscribe({
      next: liste => {
        liste.forEach(e => retenirNom(e.id, e.nom));
        // Nom pas encore disponible (MS1 arrete) : nouvel essai dans 30 s
        ids.filter(id => !noms()[id]).forEach(id => this.reessayerPlusTard(id));
      },
      error: () => ids.forEach(id => this.reessayerPlusTard(id))
    });
  }

  private reessayerPlusTard(id: string) {
    setTimeout(() => this.dejaDemandes.delete(id), 30_000);
  }

  private sansToast() { return new HttpContext().set(SANS_TOAST, true); }
}

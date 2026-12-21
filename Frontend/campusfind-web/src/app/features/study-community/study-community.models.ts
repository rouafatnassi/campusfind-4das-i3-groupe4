/** Types TypeScript de Study Community (memes noms que les entites Java / le diagramme de classes). */
export type Visibilite = 'PUBLIC' | 'PRIVE';
export type Role = 'PROPRIETAIRE' | 'MODERATEUR' | 'MEMBRE';
export type Mode = 'PRESENTIEL' | 'EN_LIGNE' | 'HYBRIDE';

export interface Matiere { id: number; code: string; nom: string; niveau: string; active: boolean; creeLe: string; }
export interface Groupe {
  id: number; matiereId: number; createurId: string; nom: string; description: string | null;
  capaciteMax: number; visibilite: Visibilite; statut: 'ACTIF' | 'ARCHIVE'; creeLe: string; modifieLe: string | null;
}
export interface GroupeVue { groupe: Groupe; membresActifs: number; monStatut: string | null; monRole: Role | null; }
export interface Adhesion {
  id: number; groupeId: number; etudiantId: string; role: Role; statut: string;
  demandeLe: string; valideeLe: string | null; sortieLe: string | null;
}
export interface Message {
  id: number; groupeId: number; auteurId: string; contenu: string;
  envoyeLe: string; modifieLe: string | null; supprimeLe: string | null;
}
export interface Seance {
  id: number; groupeId: number; organisateurId: string; titre: string; description: string | null;
  debut: string; fin: string; mode: Mode; espaceId: number | null; reservationId: number | null;
  lienVisio: string | null; capaciteMax: number; statut: string; creeLe: string;
}
export interface SeanceVue { seance: Seance; inscrits: number; maParticipation: string | null; }
export interface Participation {
  id: number; seanceId: number; etudiantId: string; statut: string; inscritLe: string; annuleLe: string | null;
}
export interface Etudiant { id: string; nom: string; }
export interface MembreProfil { adhesion: Adhesion; profil: Etudiant; }
export interface Verification {
  etudiantId: string; nomEtudiant: string; salleId: number; salleDisponible: boolean; message: string;
}

/** Salle du campus, lue chez Room Reservation (MS2) pour planifier une seance sur campus. */
export interface SalleCampus { id: number; name: string; capacity: number; status: 'ACTIVE' | 'MAINTENANCE' | 'INACTIVE'; }

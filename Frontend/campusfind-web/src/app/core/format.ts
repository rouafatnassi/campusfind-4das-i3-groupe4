import { nomEtudiant } from './annuaire';

/**
 * Fonctions de mise en forme communes a tous les microservices (noms, dates).
 * Les libelles propres a un service restent dans son dossier features/<service>/.
 */

/** Nom affichable d'un etudiant a partir de son id User Management : "2" -> "Amine Ben Ali" (lu chez MS1). */
export function nomAffiche(id: string | number | null | undefined): string {
  return id === null || id === undefined || id === '' ? '' : nomEtudiant(String(id));
}

/** Initiales pour l'avatar : "Amine Ben Ali" -> "AB". */
export function initiales(nom: string): string {
  const parts = nom.replace(/[^\p{L}\p{N}\s]/gu, ' ').split(/\s+/).filter(Boolean);
  return ((parts[0]?.[0] ?? '') + (parts[1]?.[0] ?? '')).toUpperCase() || nom.slice(0, 2).toUpperCase();
}

export function jour(v: string): string { return new Date(v).toLocaleDateString('fr-FR', { day: '2-digit' }); }
export function mois(v: string): string {
  return new Date(v).toLocaleDateString('fr-FR', { month: 'short' }).replace('.', '');
}
export function heure(v: string): string {
  return new Date(v).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
}
export function dateLongue(v: string | null): string {
  if (!v) return '';
  return new Date(v).toLocaleString('fr-FR', { weekday: 'short', day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });
}
/** "il y a 5 min", "il y a 2 h", sinon la date. */
export function depuis(v: string): string {
  const s = Math.round((Date.now() - new Date(v).getTime()) / 1000);
  if (s < 60) return "à l'instant";
  if (s < 3600) return `il y a ${Math.floor(s / 60)} min`;
  if (s < 86400) return `il y a ${Math.floor(s / 3600)} h`;
  return dateLongue(v);
}
export function estPasse(v: string): boolean { return new Date(v).getTime() < Date.now(); }

/** "2026-12-12T14:00" (input datetime-local) -> "2026-12-12T14:00:00" (LocalDateTime Java). */
export function versJava(v: string): string { return v && v.length === 16 ? v + ':00' : v; }

/** Valeur par defaut d'un champ datetime-local : dans N jours a H heures. */
export function dansJours(n: number, h: number): string {
  const d = new Date();
  d.setDate(d.getDate() + n);
  d.setHours(h, 0, 0, 0);
  const p = (x: number) => String(x).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T${p(d.getHours())}:00`;
}

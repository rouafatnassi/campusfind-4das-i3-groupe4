/** Libelles francais et couleurs des enumerations du diagramme de classes. */
const LIBELLES: Record<string, string> = {
  // VisibiliteGroupe / StatutGroupe
  PUBLIC: 'Public', PRIVE: 'Privé', ACTIF: 'Actif', ARCHIVE: 'Archivé',
  // RoleMembre
  PROPRIETAIRE: 'Propriétaire', MODERATEUR: 'Modérateur', MEMBRE: 'Membre',
  // StatutAdhesion
  EN_ATTENTE: 'En attente', ACTIVE: 'Membre actif', REFUSEE: 'Refusée', QUITTEE: 'A quitté', EXCLUE: 'Exclu(e)',
  // ModeSeance
  PRESENTIEL: 'Présentiel', EN_LIGNE: 'En ligne', HYBRIDE: 'Hybride',
  // StatutSeance
  PENDING_ROOM: 'Salle en attente', CONFIRMED: 'Confirmée', REJECTED: 'Refusée', CANCELLED: 'Annulée', COMPLETED: 'Terminée',
  // StatutParticipation
  INSCRIT: 'Inscrit(e)', ANNULE: 'Désinscrit(e)', PRESENT: 'Présent(e)', ABSENT: 'Absent(e)'
};

const TONS: Record<string, string> = {
  ACTIF: 'vert', ACTIVE: 'vert', CONFIRMED: 'vert', INSCRIT: 'vert', PRESENT: 'vert', PUBLIC: 'bleu',
  EN_ATTENTE: 'orange', PENDING_ROOM: 'orange', PRIVE: 'violet', PROPRIETAIRE: 'violet', MODERATEUR: 'bleu',
  REFUSEE: 'rouge', REJECTED: 'rouge', CANCELLED: 'rouge', EXCLUE: 'rouge', ABSENT: 'rouge',
  COMPLETED: 'gris', ARCHIVE: 'gris', QUITTEE: 'gris', ANNULE: 'gris', MEMBRE: 'gris',
  EN_LIGNE: 'bleu', PRESENTIEL: 'gris', HYBRIDE: 'violet'
};

export function libelle(v: string | null | undefined): string { return v ? (LIBELLES[v] ?? v) : ''; }
export function ton(v: string | null | undefined): string { return v ? (TONS[v] ?? 'gris') : 'gris'; }

export function initiales(id: string): string {
  const parts = id.split(/[._\s-]+/).filter(Boolean);
  return ((parts[0]?.[0] ?? '') + (parts[1]?.[0] ?? '')).toUpperCase() || id.slice(0, 2).toUpperCase();
}

/** Nom affichable : "amine.benali" -> "Amine Benali". */
export function nomAffiche(id: string): string {
  return id.split(/[._]+/).map(p => p.charAt(0).toUpperCase() + p.slice(1)).join(' ');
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
export function estPasse(v: string): boolean { return new Date(v).getTime() < Date.now(); }

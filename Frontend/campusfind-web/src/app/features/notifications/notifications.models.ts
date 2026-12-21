/** Types du Notification Service (MS7), memes noms que son diagramme de classes. */
export type TypeNotification =
  'BIENVENUE' | 'OBJET_RETROUVE' | 'COMMENTAIRE_RECU' | 'RESERVATION' | 'ACTIVITE_GROUPE' | 'SIGNALEMENT';
export type StatutNotification = 'NON_LUE' | 'LUE' | 'ARCHIVEE';
export type CanalNotification = 'IN_APP' | 'EMAIL';

export interface Notification {
  id: string;
  destinataireId: string;
  evenementId: string;
  serviceSource: string;          // ex. "study-community-service"
  titre: string;
  contenu: string;
  type: TypeNotification;
  canal: CanalNotification;
  priorite: 'NORMALE' | 'IMPORTANTE';
  statut: StatutNotification;
  ressourceType: string | null;   // GROUPE, RESERVATION, ANNONCE...
  ressourceId: string | null;
  creeLe: string;
  luLe: string | null;
}

export interface PreferenceNotification {
  utilisateurId: string;
  canauxActifs: CanalNotification[];
  typesDesactives: TypeNotification[];
  modifieLe: string | null;
}

export const LIBELLES_TYPE: Record<TypeNotification, string> = {
  ACTIVITE_GROUPE: "Groupes d'étude",
  RESERVATION: 'Réservations de salles',
  OBJET_RETROUVE: 'Objets perdus et trouvés',
  COMMENTAIRE_RECU: 'Commentaires sur mes publications',
  SIGNALEMENT: 'Suivi de mes signalements',
  BIENVENUE: 'Bienvenue et compte'
};

/** Page a ouvrir quand on clique sur une notification (null : pas de lien). */
export function lienNotification(n: Notification): string[] | null {
  switch (n.ressourceType) {
    case 'GROUPE': return n.ressourceId ? ['/app/communaute/groupes', n.ressourceId] : ['/app/communaute/groupes'];
    case 'SEANCE': return ['/app/communaute/seances'];
    case 'RESERVATION': return ['/app/reservations/miennes'];
    case 'ANNONCE': return n.ressourceId ? ['/app/objets-perdus', n.ressourceId] : ['/app/objets-perdus'];
    default: return null;
  }
}

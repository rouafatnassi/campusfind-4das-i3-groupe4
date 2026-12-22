const { TypeNotification, PrioriteNotification } = require('./enums');

/**
 * Contrat minimal d'un evenement (document de conception, section 2.4) :
 * {
 *   "eventId": "6f1c...",                      identifiant unique
 *   "sourceService": "study-community-service", microservice qui publie
 *   "eventType": "NewGroupActivity",           type d'evenement
 *   "occurredAt": "2026-12-21T14:00:00Z",      date de l'evenement
 *   "recipientIds": ["2", "3"],                 destinataires (id Keycloak / User Management)
 *   "payload": { "titre": "...", "contenu": "...", "ressourceType": "GROUPE", "ressourceId": "4" }
 * }
 */

class ErreurContrat extends Error {}

// Type de notification selon l'evenement (section 2 du document de conception)
const TYPE_PAR_EVENEMENT = {
  NewGroupActivity: TypeNotification.ACTIVITE_GROUPE,
  GroupSessionCancelled: TypeNotification.ACTIVITE_GROUPE,
  ReservationConfirmed: TypeNotification.RESERVATION,
  ReservationCancelled: TypeNotification.RESERVATION,
  ObjetRetrouve: TypeNotification.OBJET_RETROUVE,
  AnnoncePerdueCreee: TypeNotification.OBJET_RETROUVE,
  AnnonceTrouveeCreee: TypeNotification.OBJET_RETROUVE,
  AccountCreated: TypeNotification.BIENVENUE,
  PostCommented: TypeNotification.COMMENTAIRE_RECU,
  IssueStatusChanged: TypeNotification.SIGNALEMENT
};

// Si l'evenement est inconnu, on se base sur le service qui l'a publie
const TYPE_PAR_SERVICE = {
  'study-community-service': TypeNotification.ACTIVITE_GROUPE,
  'room-reservation-service': TypeNotification.RESERVATION,
  'lost-found-service': TypeNotification.OBJET_RETROUVE,
  'user-management-service': TypeNotification.BIENVENUE,
  'student-expression-service': TypeNotification.COMMENTAIRE_RECU,
  'campus-issues': TypeNotification.SIGNALEMENT
};

const TITRES = {
  NewGroupActivity: 'Nouvelle activité dans votre groupe',
  GroupSessionCancelled: 'Séance de révision annulée',
  ReservationConfirmed: 'Réservation de salle confirmée',
  ReservationCancelled: 'Réservation de salle annulée',
  ObjetRetrouve: 'Votre objet a peut-être été retrouvé',
  AnnoncePerdueCreee: 'Nouvel objet perdu déclaré',
  AnnonceTrouveeCreee: 'Nouvel objet trouvé déclaré',
  AccountCreated: 'Bienvenue sur CampusFind',
  PostCommented: 'Nouveau commentaire sur votre publication',
  IssueStatusChanged: 'Votre signalement a évolué'
};

/** Date Java envoyee en tableau ([2026,12,22,14,0]) ou en texte -> Date JavaScript. */
function versDate(v) {
  if (!v) return new Date();
  if (Array.isArray(v)) {
    const [a, mo, j, h = 0, mi = 0, s = 0] = v;
    return new Date(a, mo - 1, j, h, mi, s);
  }
  const d = new Date(v);
  return Number.isNaN(d.getTime()) ? new Date() : d;
}

/** "2026-12-22" ou [2026,12,22] -> "22/12/2026" ; "14:00:00" ou [14,0] -> "14:00". */
function dateFr(v) {
  if (Array.isArray(v)) return `${String(v[2]).padStart(2, '0')}/${String(v[1]).padStart(2, '0')}/${v[0]}`;
  const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(String(v ?? ''));
  return m ? `${m[3]}/${m[2]}/${m[1]}` : String(v ?? '');
}
function heureFr(v) {
  if (Array.isArray(v)) return `${String(v[0]).padStart(2, '0')}:${String(v[1] ?? 0).padStart(2, '0')}`;
  return String(v ?? '').slice(0, 5);
}

/**
 * Adaptateur pour Room Reservation (MS2) : son evenement actuel n'a pas encore
 * recipientIds ni sourceService. On le traduit vers le contrat commun, sans modifier MS2.
 * Exemple recu : { eventType: "reservation.confirmed", studentId: "1", reservationId: 7, ... }
 */
function depuisRoomReservation(e) {
  const annulee = e.eventType === 'reservation.cancelled';
  const quand = `le ${dateFr(e.reservationDate)} de ${heureFr(e.startTime)} à ${heureFr(e.endTime)}`;
  return {
    eventId: e.eventId,
    sourceService: 'room-reservation-service',
    eventType: annulee ? 'ReservationCancelled' : 'ReservationConfirmed',
    occurredAt: e.occurredAt,
    recipientIds: [e.studentId],
    payload: {
      titre: annulee ? TITRES.ReservationCancelled : TITRES.ReservationConfirmed,
      contenu: `Votre réservation de la salle n°${e.studySpaceId} ${quand} est ${annulee ? 'annulée' : 'confirmée'}.`,
      priorite: annulee ? PrioriteNotification.IMPORTANTE : PrioriteNotification.NORMALE,
      ressourceType: 'RESERVATION',
      ressourceId: e.reservationId != null ? String(e.reservationId) : null
    }
  };
}

/**
 * Verifie un evenement recu et le met au format interne.
 * Leve ErreurContrat si l'evenement est inutilisable (il partira dans la DLQ).
 */
function normaliser(brut) {
  if (!brut || typeof brut !== 'object') throw new ErreurContrat('Evenement vide ou non JSON');

  const e = (typeof brut.eventType === 'string' && brut.eventType.startsWith('reservation.') && brut.studentId)
    ? depuisRoomReservation(brut)
    : brut;

  const destinataires = [...new Set((e.recipientIds ?? (e.recipientId ? [e.recipientId] : []))
    .filter(id => id !== null && id !== undefined && String(id).trim() !== '')
    .map(id => String(id).trim()))];

  if (!e.eventId) throw new ErreurContrat('eventId manquant');
  if (!e.sourceService) throw new ErreurContrat('sourceService manquant');
  if (!e.eventType) throw new ErreurContrat('eventType manquant');
  if (destinataires.length === 0) throw new ErreurContrat('recipientIds vide');

  const payload = e.payload ?? {};
  const type = TYPE_PAR_EVENEMENT[e.eventType] ?? TYPE_PAR_SERVICE[e.sourceService] ?? TypeNotification.ACTIVITE_GROUPE;
  const priorite = payload.priorite === PrioriteNotification.IMPORTANTE
    ? PrioriteNotification.IMPORTANTE : PrioriteNotification.NORMALE;

  return {
    evenementId: String(e.eventId),
    serviceSource: String(e.sourceService),
    typeEvenement: String(e.eventType),
    survenuLe: versDate(e.occurredAt),
    destinataires,
    type,
    titre: payload.titre || TITRES[e.eventType] || 'Nouvelle notification',
    contenu: payload.contenu || payload.message || '',
    priorite,
    ressourceType: payload.ressourceType ?? null,
    ressourceId: payload.ressourceId != null ? String(payload.ressourceId) : null
  };
}

module.exports = { normaliser, ErreurContrat };

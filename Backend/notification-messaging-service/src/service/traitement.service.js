const { store } = require('../store');
const { normaliser } = require('../domain/evenement');
const { CanalNotification, StatutLivraison, StatutTraitement } = require('../domain/enums');

/** PreferenceNotification.autorise(type, canal) du diagramme de classes. */
function autorise(preferences, type, canal) {
  if (!preferences) return true; // pas de preferences enregistrees : tout est active
  return preferences.canauxActifs.includes(canal) && !preferences.typesDesactives.includes(type);
}

/**
 * Traite un evenement recu depuis RabbitMQ :
 *  1. verifie le contrat (sinon ErreurContrat -> DLQ),
 *  2. ignore les doublons (EvenementTraite),
 *  3. cree une notification par destinataire, si ses preferences l'autorisent,
 *  4. marque l'evenement comme TRAITE.
 * Renvoie un resume (utile pour les logs et les tests).
 */
async function traiterEvenement(brut) {
  const evt = normaliser(brut);
  const s = store();

  if (await s.evenementDejaTraite(evt.serviceSource, evt.evenementId)) {
    return { statut: 'DOUBLON', evenementId: evt.evenementId, creees: 0, ignorees: evt.destinataires.length };
  }

  let creees = 0;
  let ignorees = 0;
  for (const destinataireId of evt.destinataires) {
    const preferences = await s.lirePreferences(destinataireId);
    if (!autorise(preferences, evt.type, CanalNotification.IN_APP)) { ignorees++; continue; }

    const notification = await s.creerNotification({
      destinataireId,
      evenementId: evt.evenementId,
      serviceSource: evt.serviceSource,
      titre: evt.titre,
      contenu: evt.contenu,
      type: evt.type,
      canal: CanalNotification.IN_APP,
      priorite: evt.priorite,
      ressourceType: evt.ressourceType,
      ressourceId: evt.ressourceId,
      creeLe: evt.survenuLe
    });
    if (!notification) { ignorees++; continue; } // deja creee lors d'une tentative precedente

    // Canal IN_APP : la notification est disponible des qu'elle est enregistree
    await s.creerTentative({
      notificationId: notification.id, canal: CanalNotification.IN_APP,
      statut: StatutLivraison.ENVOYEE, nombreTentatives: 1
    });
    creees++;
  }

  await s.marquerEvenement(evt, StatutTraitement.TRAITE);
  return { statut: 'TRAITE', evenementId: evt.evenementId, typeEvenement: evt.typeEvenement,
           serviceSource: evt.serviceSource, creees, ignorees };
}

module.exports = { traiterEvenement, autorise };

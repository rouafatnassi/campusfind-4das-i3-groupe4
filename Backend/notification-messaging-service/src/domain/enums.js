// Enumerations du diagramme de classes (document de conception du Notification Service).

const TypeNotification = Object.freeze({
  BIENVENUE: 'BIENVENUE',
  OBJET_RETROUVE: 'OBJET_RETROUVE',
  COMMENTAIRE_RECU: 'COMMENTAIRE_RECU',
  RESERVATION: 'RESERVATION',
  ACTIVITE_GROUPE: 'ACTIVITE_GROUPE',
  SIGNALEMENT: 'SIGNALEMENT'
});

const CanalNotification = Object.freeze({ IN_APP: 'IN_APP', EMAIL: 'EMAIL' });

const StatutNotification = Object.freeze({ NON_LUE: 'NON_LUE', LUE: 'LUE', ARCHIVEE: 'ARCHIVEE' });

const PrioriteNotification = Object.freeze({ NORMALE: 'NORMALE', IMPORTANTE: 'IMPORTANTE' });

const StatutLivraison = Object.freeze({
  EN_ATTENTE: 'EN_ATTENTE', ENVOYEE: 'ENVOYEE', A_REESSAYER: 'A_REESSAYER', ECHEC: 'ECHEC'
});

const StatutTraitement = Object.freeze({ RECU: 'RECU', TRAITE: 'TRAITE', ECHEC: 'ECHEC' });

module.exports = {
  TypeNotification, CanalNotification, StatutNotification,
  PrioriteNotification, StatutLivraison, StatutTraitement
};

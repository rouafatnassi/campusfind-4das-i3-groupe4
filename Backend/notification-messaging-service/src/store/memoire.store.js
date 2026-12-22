const crypto = require('node:crypto');
const { StatutNotification, CanalNotification } = require('../domain/enums');

// Stockage en memoire : meme interface que mongo.store.js.
// Utile pour une demo sans MongoDB (npm run start:memoire) et pour les tests.
// Les donnees sont perdues a l'arret du service.

function creerStoreMemoire() {
  const notifications = [];
  const preferences = new Map();
  const evenements = new Map();
  const tentatives = [];
  const copie = o => (o ? structuredClone(o) : null);
  const trouver = (id, destinataireId) => notifications.find(n => n.id === id && n.destinataireId === destinataireId);

  return {
    nom: 'memoire',
    async demarrer() {},
    async arreter() {},
    disponible() { return true; },

    async evenementDejaTraite(serviceSource, evenementId) {
      return evenements.get(`${serviceSource}|${evenementId}`)?.statut === 'TRAITE';
    },
    async marquerEvenement({ evenementId, serviceSource, typeEvenement }, statut) {
      evenements.set(`${serviceSource}|${evenementId}`,
        { id: crypto.randomUUID(), evenementId, serviceSource, typeEvenement, statut, traiteLe: new Date() });
    },

    async creerNotification(doc) {
      if (notifications.some(n => n.serviceSource === doc.serviceSource && n.evenementId === doc.evenementId
                                  && n.destinataireId === doc.destinataireId)) return null;
      const n = {
        id: crypto.randomBytes(12).toString('hex'), canal: CanalNotification.IN_APP,
        statut: StatutNotification.NON_LUE, creeLe: new Date(), luLe: null,
        ressourceType: null, ressourceId: null, ...doc
      };
      notifications.push(n);
      return copie(n);
    },
    async creerTentative(doc) { tentatives.push({ id: crypto.randomUUID(), tenteLe: new Date(), ...doc }); },

    async listerNotifications(destinataireId, statut) {
      return notifications
        .filter(n => n.destinataireId === destinataireId
                     && (statut ? n.statut === statut : n.statut !== StatutNotification.ARCHIVEE))
        .sort((a, b) => b.creeLe - a.creeLe).slice(0, 200).map(copie);
    },
    async compterNonLues(destinataireId) {
      return notifications.filter(n => n.destinataireId === destinataireId && n.statut === StatutNotification.NON_LUE).length;
    },
    async marquerLue(id, destinataireId) {
      const n = trouver(id, destinataireId);
      if (!n) return null;
      if (n.statut === StatutNotification.NON_LUE) n.statut = StatutNotification.LUE;
      n.luLe ??= new Date();
      return copie(n);
    },
    async archiver(id, destinataireId) {
      const n = trouver(id, destinataireId);
      if (!n) return null;
      n.statut = StatutNotification.ARCHIVEE;
      n.luLe ??= new Date();
      return copie(n);
    },
    async toutMarquerLu(destinataireId) {
      let c = 0;
      for (const n of notifications) {
        if (n.destinataireId === destinataireId && n.statut === StatutNotification.NON_LUE) {
          n.statut = StatutNotification.LUE; n.luLe = new Date(); c++;
        }
      }
      return c;
    },

    async lirePreferences(utilisateurId) { return copie(preferences.get(utilisateurId)); },
    async ecrirePreferences(utilisateurId, { canauxActifs, typesDesactives }) {
      const p = { id: preferences.get(utilisateurId)?.id ?? crypto.randomUUID(),
                  utilisateurId, canauxActifs, typesDesactives, modifieLe: new Date() };
      preferences.set(utilisateurId, p);
      return copie(p);
    },

    // Pour les tests uniquement
    _tentatives: tentatives
  };
}

module.exports = { creerStoreMemoire };

const mongoose = require('mongoose');
const Notification = require('../models/notification.model');
const PreferenceNotification = require('../models/preference.model');
const EvenementTraite = require('../models/evenement-traite.model');
const TentativeEnvoi = require('../models/tentative-envoi.model');
const { StatutNotification } = require('../domain/enums');

// Stockage MongoDB (base notifications_db), conforme au document de conception.

const enJson = d => (d ? d.toJSON() : null);
const idValide = id => mongoose.isValidObjectId(id);

module.exports = {
  nom: 'mongo',

  async demarrer(url) {
    await mongoose.connect(url, { serverSelectionTimeoutMS: 5000 });
    await Promise.all([Notification, PreferenceNotification, EvenementTraite, TentativeEnvoi].map(m => m.syncIndexes()));
  },
  async arreter() { await mongoose.disconnect(); },
  disponible() { return mongoose.connection.readyState === 1; },

  // ---------- Evenements traites ----------
  async evenementDejaTraite(serviceSource, evenementId) {
    return !!(await EvenementTraite.exists({ serviceSource, evenementId, statut: 'TRAITE' }));
  },
  async marquerEvenement({ evenementId, serviceSource, typeEvenement }, statut) {
    await EvenementTraite.updateOne(
      { serviceSource, evenementId },
      { $set: { typeEvenement, statut, traiteLe: new Date() } },
      { upsert: true });
  },

  // ---------- Notifications ----------
  async creerNotification(doc) {
    try {
      return enJson(await Notification.create(doc));
    } catch (e) {
      if (e.code === 11000) return null; // deja creee pour ce destinataire (index unique)
      throw e;
    }
  },
  async creerTentative(doc) { await TentativeEnvoi.create(doc); },

  async listerNotifications(destinataireId, statut) {
    const filtre = { destinataireId };
    filtre.statut = statut ? statut : { $ne: StatutNotification.ARCHIVEE };
    return (await Notification.find(filtre).sort({ creeLe: -1 }).limit(200)).map(enJson);
  },
  async compterNonLues(destinataireId) {
    return Notification.countDocuments({ destinataireId, statut: StatutNotification.NON_LUE });
  },
  async marquerLue(id, destinataireId) {
    if (!idValide(id)) return null;
    return enJson(await Notification.findOneAndUpdate(
      { _id: id, destinataireId },
      [{ $set: { statut: { $cond: [{ $eq: ['$statut', StatutNotification.NON_LUE] }, StatutNotification.LUE, '$statut'] },
                 luLe: { $ifNull: ['$luLe', '$$NOW'] } } }],
      { new: true }));
  },
  async archiver(id, destinataireId) {
    if (!idValide(id)) return null;
    return enJson(await Notification.findOneAndUpdate(
      { _id: id, destinataireId },
      [{ $set: { statut: StatutNotification.ARCHIVEE, luLe: { $ifNull: ['$luLe', '$$NOW'] } } }],
      { new: true }));
  },
  async toutMarquerLu(destinataireId) {
    const r = await Notification.updateMany(
      { destinataireId, statut: StatutNotification.NON_LUE },
      { $set: { statut: StatutNotification.LUE, luLe: new Date() } });
    return r.modifiedCount;
  },

  // ---------- Preferences ----------
  async lirePreferences(utilisateurId) {
    return enJson(await PreferenceNotification.findOne({ utilisateurId }));
  },
  async ecrirePreferences(utilisateurId, { canauxActifs, typesDesactives }) {
    return enJson(await PreferenceNotification.findOneAndUpdate(
      { utilisateurId },
      { $set: { canauxActifs, typesDesactives, modifieLe: new Date() } },
      { new: true, upsert: true, runValidators: true }));
  }
};

const mongoose = require('mongoose');
const { TypeNotification, CanalNotification, PrioriteNotification, StatutNotification } = require('../domain/enums');

// Document Notification (collection "notifications").
const notificationSchema = new mongoose.Schema({
  destinataireId: { type: String, required: true },        // id de l'etudiant (Keycloak sub / User Management)
  evenementId:    { type: String, required: true },
  serviceSource:  { type: String, required: true },
  titre:          { type: String, required: true },
  contenu:        { type: String, default: '' },
  type:           { type: String, enum: Object.values(TypeNotification), required: true },
  canal:          { type: String, enum: Object.values(CanalNotification), default: CanalNotification.IN_APP },
  priorite:       { type: String, enum: Object.values(PrioriteNotification), default: PrioriteNotification.NORMALE },
  statut:         { type: String, enum: Object.values(StatutNotification), default: StatutNotification.NON_LUE },
  ressourceType:  { type: String, default: null },
  ressourceId:    { type: String, default: null },
  creeLe:         { type: Date, default: Date.now },
  luLe:           { type: Date, default: null }
}, { collection: 'notifications', versionKey: false });

// Index prevus par la conception
notificationSchema.index({ destinataireId: 1, creeLe: -1 });
notificationSchema.index({ destinataireId: 1, statut: 1 });
// Une seule notification par evenement et par destinataire
notificationSchema.index({ serviceSource: 1, evenementId: 1, destinataireId: 1 }, { unique: true });

// JSON renvoye au frontend : "id" au lieu de "_id"
notificationSchema.set('toJSON', {
  transform: (doc, ret) => { ret.id = String(ret._id); delete ret._id; return ret; }
});

module.exports = mongoose.model('Notification', notificationSchema);

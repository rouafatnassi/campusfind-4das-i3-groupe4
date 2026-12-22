const mongoose = require('mongoose');
const { CanalNotification, StatutLivraison } = require('../domain/enums');

// Document TentativeEnvoi (collection "delivery_attempts") : suivi de la livraison d'une notification.
const tentativeSchema = new mongoose.Schema({
  notificationId:    { type: String, required: true, index: true },
  canal:             { type: String, enum: Object.values(CanalNotification), default: CanalNotification.IN_APP },
  statut:            { type: String, enum: Object.values(StatutLivraison), default: StatutLivraison.EN_ATTENTE },
  nombreTentatives:  { type: Number, default: 0 },
  derniereErreur:    { type: String, default: null },
  tenteLe:           { type: Date, default: Date.now }
}, { collection: 'delivery_attempts', versionKey: false });

module.exports = mongoose.model('TentativeEnvoi', tentativeSchema);

const mongoose = require('mongoose');
const { StatutTraitement } = require('../domain/enums');

// Document EvenementTraite (collection "processed_events") : evite de traiter deux fois le meme evenement.
const evenementSchema = new mongoose.Schema({
  evenementId:   { type: String, required: true },
  serviceSource: { type: String, required: true },
  typeEvenement: { type: String, required: true },
  statut:        { type: String, enum: Object.values(StatutTraitement), default: StatutTraitement.RECU },
  traiteLe:      { type: Date, default: null }
}, { collection: 'processed_events', versionKey: false });

// Deduplication : couple (serviceSource, evenementId) unique
evenementSchema.index({ serviceSource: 1, evenementId: 1 }, { unique: true });

module.exports = mongoose.model('EvenementTraite', evenementSchema);

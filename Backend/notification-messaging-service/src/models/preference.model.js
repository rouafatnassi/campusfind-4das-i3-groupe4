const mongoose = require('mongoose');
const { CanalNotification, TypeNotification } = require('../domain/enums');

// Document PreferenceNotification (collection "notification_preferences").
const preferenceSchema = new mongoose.Schema({
  utilisateurId:   { type: String, required: true, unique: true },
  canauxActifs:    { type: [{ type: String, enum: Object.values(CanalNotification) }], default: [CanalNotification.IN_APP] },
  typesDesactives: { type: [{ type: String, enum: Object.values(TypeNotification) }], default: [] },
  modifieLe:       { type: Date, default: Date.now }
}, { collection: 'notification_preferences', versionKey: false });

preferenceSchema.set('toJSON', {
  transform: (doc, ret) => { ret.id = String(ret._id); delete ret._id; return ret; }
});

module.exports = mongoose.model('PreferenceNotification', preferenceSchema);

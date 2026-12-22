const express = require('express');
const { store } = require('../store');
const { identite } = require('../middleware/identite');
const { CanalNotification, StatutNotification, TypeNotification } = require('../domain/enums');

// Contrats d'API du document de conception (section 3).
// Chaque etudiant ne voit et ne modifie que SES notifications et SES preferences.
const router = express.Router();
router.use(identite);

// GET /api/notifications/me?statut=NON_LUE|LUE|ARCHIVEE  (par defaut : tout sauf les archivees)
router.get('/me', async (req, res) => {
  const statut = req.query.statut;
  if (statut && !Object.values(StatutNotification).includes(statut)) {
    return res.status(400).json({ message: 'Statut inconnu : ' + statut });
  }
  res.json(await store().listerNotifications(req.utilisateurId, statut));
});

// GET /api/notifications/me/unread-count
router.get('/me/unread-count', async (req, res) => {
  res.json({ count: await store().compterNonLues(req.utilisateurId) });
});

// PATCH /api/notifications/me/read-all
router.patch('/me/read-all', async (req, res) => {
  res.json({ modifiees: await store().toutMarquerLu(req.utilisateurId) });
});

// GET /api/notifications/preferences/me
router.get('/preferences/me', async (req, res) => {
  const p = await store().lirePreferences(req.utilisateurId);
  res.json(p ?? { utilisateurId: req.utilisateurId, canauxActifs: [CanalNotification.IN_APP], typesDesactives: [], modifieLe: null });
});

// PUT /api/notifications/preferences/me   { "canauxActifs": ["IN_APP"], "typesDesactives": ["RESERVATION"] }
router.put('/preferences/me', async (req, res) => {
  const { canauxActifs, typesDesactives } = req.body ?? {};
  const listeValide = (l, valeurs) => Array.isArray(l) && l.every(v => valeurs.includes(v));
  if (!listeValide(canauxActifs, Object.values(CanalNotification))
      || !listeValide(typesDesactives, Object.values(TypeNotification))) {
    return res.status(400).json({
      message: 'Preferences invalides',
      canauxPossibles: Object.values(CanalNotification),
      typesPossibles: Object.values(TypeNotification)
    });
  }
  res.json(await store().ecrirePreferences(req.utilisateurId,
    { canauxActifs: [...new Set(canauxActifs)], typesDesactives: [...new Set(typesDesactives)] }));
});

// PATCH /api/notifications/{id}/read   (Notification.marquerLue())
router.patch('/:id/read', async (req, res) => {
  const n = await store().marquerLue(req.params.id, req.utilisateurId);
  if (!n) return res.status(404).json({ message: 'Notification introuvable' });
  res.json(n);
});

// PATCH /api/notifications/{id}/archive   (Notification.archiver())
router.patch('/:id/archive', async (req, res) => {
  const n = await store().archiver(req.params.id, req.utilisateurId);
  if (!n) return res.status(404).json({ message: 'Notification introuvable' });
  res.json(n);
});

module.exports = router;

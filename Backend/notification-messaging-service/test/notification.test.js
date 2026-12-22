// Tests du Notification Service avec le stockage memoire (aucun MongoDB ni RabbitMQ requis).
// Lancer : npm test
const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const { utiliser } = require('../src/store');
const { creerStoreMemoire } = require('../src/store/memoire.store');
const { traiterEvenement } = require('../src/service/traitement.service');
const { ErreurContrat } = require('../src/domain/evenement');

const store = creerStoreMemoire();
utiliser(store);
const app = require('../src/app');

let serveur;
let base;
before(() => new Promise(r => { serveur = app.listen(0, () => { base = `http://localhost:${serveur.address().port}`; r(); }); }));
after(() => new Promise(r => serveur.close(r)));

const appel = (chemin, etudiant, options = {}) => fetch(base + chemin, {
  ...options,
  headers: { 'Content-Type': 'application/json', ...(etudiant ? { 'X-Student-Id': etudiant } : {}) }
});

const evenementMs5 = (id, destinataires) => ({
  eventId: id, sourceService: 'study-community-service', eventType: 'NewGroupActivity',
  occurredAt: '2026-12-21T10:00:00Z', recipientIds: destinataires,
  payload: { titre: 'Nouvelle séance', contenu: 'Roua a planifié une séance.', ressourceType: 'GROUPE', ressourceId: 4 }
});

test('un evenement MS5 cree une notification par destinataire', async () => {
  const r = await traiterEvenement(evenementMs5('e1', ['2', '3', '2']));
  assert.equal(r.statut, 'TRAITE');
  assert.equal(r.creees, 2);
  const liste = await store.listerNotifications('2');
  assert.equal(liste.length, 1);
  assert.equal(liste[0].type, 'ACTIVITE_GROUPE');
  assert.equal(liste[0].ressourceId, '4');
  assert.equal(store._tentatives.length, 2);
});

test('le meme evenement recu deux fois est ignore', async () => {
  const r = await traiterEvenement(evenementMs5('e1', ['2', '3']));
  assert.equal(r.statut, 'DOUBLON');
  assert.equal((await store.listerNotifications('2')).length, 1);
});

test('l evenement actuel de Room Reservation est traduit', async () => {
  const r = await traiterEvenement({
    eventId: 'r1', eventType: 'reservation.confirmed', occurredAt: [2026, 12, 21, 9, 30, 0],
    reservationId: 7, studentId: '5', reservationDate: '2026-12-22', startTime: '14:00:00', endTime: '16:00:00',
    studySpaceId: 3, sessionId: '12', groupId: '4'
  });
  assert.equal(r.serviceSource, 'room-reservation-service');
  const [n] = await store.listerNotifications('5');
  assert.equal(n.type, 'RESERVATION');
  assert.equal(n.titre, 'Réservation de salle confirmée');
  assert.match(n.contenu, /salle n°3 le 22\/12\/2026 de 14:00 à 16:00 est confirmée/);
});

test('un evenement sans destinataire est refuse (DLQ)', async () => {
  await assert.rejects(() => traiterEvenement({ eventId: 'x', sourceService: 's', eventType: 't', recipientIds: [] }), ErreurContrat);
});

test('les preferences desactivent une categorie', async () => {
  const put = await appel('/api/notifications/preferences/me', '6', {
    method: 'PUT', body: JSON.stringify({ canauxActifs: ['IN_APP'], typesDesactives: ['ACTIVITE_GROUPE'] })
  });
  assert.equal(put.status, 200);
  const r = await traiterEvenement(evenementMs5('e2', ['6']));
  assert.equal(r.creees, 0);
  const mauvais = await appel('/api/notifications/preferences/me', '6', {
    method: 'PUT', body: JSON.stringify({ canauxActifs: ['SMS'], typesDesactives: [] })
  });
  assert.equal(mauvais.status, 400);
});

test('API REST : lister, compter, marquer lue, tout lire, archiver', async () => {
  assert.equal((await appel('/api/notifications/me')).status, 401);

  let res = await appel('/api/notifications/me/unread-count', '3');
  assert.deepEqual(await res.json(), { count: 1 });

  const [n] = await (await appel('/api/notifications/me', '3')).json();
  assert.equal(n.statut, 'NON_LUE');

  // un autre etudiant ne peut pas lire la notification de "3"
  assert.equal((await appel(`/api/notifications/${n.id}/read`, '2', { method: 'PATCH' })).status, 404);

  res = await appel(`/api/notifications/${n.id}/read`, '3', { method: 'PATCH' });
  assert.equal((await res.json()).statut, 'LUE');

  await traiterEvenement(evenementMs5('e3', ['3']));
  res = await appel('/api/notifications/me/read-all', '3', { method: 'PATCH' });
  assert.deepEqual(await res.json(), { modifiees: 1 });

  res = await appel(`/api/notifications/${n.id}/archive`, '3', { method: 'PATCH' });
  assert.equal((await res.json()).statut, 'ARCHIVEE');
  assert.equal((await (await appel('/api/notifications/me', '3')).json()).length, 1);
  assert.equal((await (await appel('/api/notifications/me?statut=ARCHIVEE', '3')).json()).length, 1);
});

test('sante au format Actuator', async () => {
  const res = await fetch(base + '/actuator/health');
  const body = await res.json();
  assert.equal(body.status, 'UP');
  assert.equal(body.components.stockage.details.type, 'memoire');
});

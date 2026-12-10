// Mock S6 : simule MS1 User Management et MS2 Room Reservation.
// Il s'enregistre dans Eureka sous les deux noms, comme Meeting dans le projet de classe.
// Study Community peut donc appeler ces services par leur NOM (OpenFeign), sans URL en dur.
// A supprimer quand les vrais services de Ahmed (MS1) et Oumayma (MS2) seront prets.

const http = require('node:http');
const { Eureka } = require('eureka-js-client');

const PORT = Number(process.env.PORT || 8099);

// ---------- Donnees simulees ----------
const etudiants = {
  '1': 'Roua Fatnassi',
  'roua.fatnassi': 'Roua Fatnassi',
  'amine.benali': 'Amine Ben Ali',
  'sarra.trabelsi': 'Sarra Trabelsi'
};
// salle 10 : libre / salle 20 : occupee / autre : introuvable (404)
let prochainIdReservation = 1;

function envoyer(res, status, data) {
  res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8' });
  res.end(data === undefined ? '' : JSON.stringify(data));
}

function lireCorps(req) {
  return new Promise((resolve) => {
    let body = '';
    req.on('data', (c) => (body += c));
    req.on('end', () => {
      try { resolve(body ? JSON.parse(body) : {}); } catch { resolve({}); }
    });
  });
}

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, 'http://localhost');
  console.log(`[mock-s6] ${req.method} ${url.pathname}${url.search}`);

  if (req.method === 'GET' && (url.pathname === '/health')) {
    return envoyer(res, 200, { status: 'UP' });
  }
  if (req.method === 'GET' && (url.pathname === '/info')) {
    return envoyer(res, 200, { name: 'mock-s6', version: '1.0.0' });
  }

  // ----- MS1 : GET /internal/users/{id} -----
  const user = url.pathname.match(/^\/internal\/users\/([^/]+)$/);
  if (req.method === 'GET' && user) {
    const id = decodeURIComponent(user[1]);
    if (!etudiants[id]) return envoyer(res, 404, { message: 'Etudiant introuvable' });
    return envoyer(res, 200, { id, nom: etudiants[id] });
  }

  // ----- MS2 : GET /api/reservations/availability -----
  if (req.method === 'GET' && url.pathname === '/api/reservations/availability') {
    const salleId = Number(url.searchParams.get('salleId'));
    if (salleId !== 10 && salleId !== 20) return envoyer(res, 404, { message: 'Salle introuvable' });
    return envoyer(res, 200, { salleId, disponible: salleId === 10 });
  }

  // ----- MS2 : POST /api/reservations -----
  if (req.method === 'POST' && url.pathname === '/api/reservations') {
    const body = await lireCorps(req);
    const salleId = Number(body.salleId);
    if (salleId !== 10 && salleId !== 20) return envoyer(res, 404, { message: 'Salle introuvable' });
    if (salleId === 20) return envoyer(res, 200, { id: null, statut: 'REJECTED' });
    return envoyer(res, 201, { id: prochainIdReservation++, statut: 'CONFIRMED' });
  }

  return envoyer(res, 404, { message: 'Endpoint introuvable' });
});

// ---------- Enregistrement Eureka sous deux noms ----------
function clientEureka(appName, vipAddress) {
  const client = new Eureka({
    instance: {
      app: appName,
      instanceId: `localhost:${vipAddress}:${PORT}`,
      hostName: 'localhost',
      ipAddr: '127.0.0.1',
      homePageUrl: `http://localhost:${PORT}/`,
      statusPageUrl: `http://localhost:${PORT}/info`,
      healthCheckUrl: `http://localhost:${PORT}/health`,
      port: { '$': PORT, '@enabled': 'true' },
      vipAddress, // nom utilise par OpenFeign : @FeignClient(name = "...")
      dataCenterInfo: {
        '@class': 'com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo',
        name: 'MyOwn'
      }
    },
    eureka: { host: 'localhost', port: 8761, servicePath: '/eureka/apps/', registerWithEureka: true, fetchRegistry: false }
  });
  client.logger.level('warn');
  return client;
}

const clients = [
  clientEureka('USER-MANAGEMENT-SERVICE', 'user-management-service'),
  clientEureka('ROOM-RESERVATION-SERVICE', 'room-reservation-service')
];

server.listen(PORT, '0.0.0.0', () => {
  console.log(`Mock S6 demarre sur http://localhost:${PORT}`);
  clients.forEach((c) => c.start((err) => {
    if (err) console.error('Erreur Eureka :', err.message || err);
  }));
  console.log('Enregistrement Eureka : USER-MANAGEMENT-SERVICE et ROOM-RESERVATION-SERVICE');
});

function shutdown() {
  clients.forEach((c) => c.stop());
  server.close(() => process.exit(0));
}
process.on('SIGINT', shutdown);
process.on('SIGTERM', shutdown);

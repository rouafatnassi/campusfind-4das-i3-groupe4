const app = require('./app');
const { utiliser } = require('./store');
const mongoStore = require('./store/mongo.store');
const { creerStoreMemoire } = require('./store/memoire.store');
const { demarrerConsommateur } = require('./consumer/notification.consumer');
const { creerClientEureka } = require('./eureka');
const { PORT, STOCKAGE, MONGO_URL, EUREKA_ACTIVE } = require('./config');

async function main() {
  // 1. Stockage d'abord : le worker doit pouvoir enregistrer les notifications
  if (STOCKAGE === 'memoire') {
    utiliser(creerStoreMemoire());
    console.log('Stockage : MEMOIRE (demo, donnees perdues a l\'arret)');
  } else {
    try {
      await mongoStore.demarrer(MONGO_URL);
      utiliser(mongoStore);
      console.log('MongoDB connecte : ' + MONGO_URL);
    } catch (e) {
      console.error(`MongoDB inaccessible (${MONGO_URL}) : ${e.message}`);
      console.error('Demarrez MongoDB (docker compose -f docker-compose.infra.yml up -d mongo)');
      console.error('ou lancez une demo sans base : npm run start:memoire');
      process.exit(1);
    }
  }

  // 2. Serveur HTTP + enregistrement Eureka
  const eureka = EUREKA_ACTIVE ? creerClientEureka() : null;
  const server = app.listen(PORT, '0.0.0.0', () => {
    console.log(`Notification Service sur http://localhost:${PORT}`);
    eureka?.start(err => {
      if (err) console.error('Eureka : enregistrement impossible (' + (err.message || err) + ')');
      else console.log('Eureka : NOTIFICATION-SERVICE enregistre');
    });
  });

  // 3. Worker RabbitMQ
  demarrerConsommateur();

  const arreter = () => {
    console.log('Arret du Notification Service...');
    server.close();
    // Desinscription Eureka, sans attendre plus de 2 s si Eureka est arrete
    setTimeout(() => process.exit(0), 2000).unref();
    if (eureka) eureka.stop(() => process.exit(0)); else process.exit(0);
  };
  process.on('SIGINT', arreter);
  process.on('SIGTERM', arreter);
}

main().catch(e => {
  console.error('Demarrage impossible :', e.message);
  process.exit(1);
});

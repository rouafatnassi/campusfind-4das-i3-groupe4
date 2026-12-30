// Configuration du Notification Service (MS7).
// Chaque valeur peut etre remplacee par une variable d'environnement (utile pour Docker).

const memoireDemandee = process.argv.includes('--memoire');

module.exports = {
  PORT: Number(process.env.PORT || 8087),

  // Stockage : "mongo" (par defaut, conforme a la conception) ou "memoire" (demo sans MongoDB)
  STOCKAGE: memoireDemandee ? 'memoire' : (process.env.STOCKAGE || 'mongo'),
  MONGO_URL: process.env.MONGO_URL || 'mongodb://localhost:27017/notifications_db',

  // RabbitMQ : la file lue par le worker et sa file d'erreurs (DLQ)
  RABBITMQ_URL: process.env.RABBITMQ_URL || 'amqp://guest:guest@localhost:5672',
  NOTIFICATION_QUEUE: process.env.NOTIFICATION_QUEUE || 'notifications.queue',
  NOTIFICATION_DLQ: process.env.NOTIFICATION_DLQ || 'notifications.dlq',
  MAX_TENTATIVES: Number(process.env.MAX_TENTATIVES || 3),

  // Exchanges topic des producteurs (memes noms que cote Java) et leurs cles
  BINDINGS: [
    { exchange: 'community.events', cle: 'community.#' },     // MS5 Study Community
    { exchange: 'reservation.events', cle: 'reservation.#' },  // MS2 Room Reservation
    { exchange: 'lostfound.events', cle: 'lostfound.#' },      // MS3 Lost & Found
    { exchange: 'issues.events', cle: 'issues.#' },            // MS6 Campus Issues
    { exchange: 'campusfind.notifications', cle: 'PostCommented' } // MS4 Student Expression
  ],

  // Eureka : la Gateway route /api/notifications/** vers lb://notification-service
  EUREKA_ACTIVE: (process.env.EUREKA_ACTIVE || 'true') === 'true',
  EUREKA_HOST: process.env.EUREKA_HOST || 'localhost',
  EUREKA_PORT: Number(process.env.EUREKA_PORT || 8761),
  INSTANCE_HOST: process.env.INSTANCE_HOST || 'localhost',
  INSTANCE_IP: process.env.INSTANCE_IP || '127.0.0.1',

  // Identite : JWT Keycloak (si l'URL JWKS est fournie) ou entete X-Student-Id en mode demo
  KEYCLOAK_JWKS_URL: process.env.KEYCLOAK_JWKS_URL || '',
  KEYCLOAK_ISSUER: process.env.KEYCLOAK_ISSUER || '',
  MODE_DEMO: (process.env.MODE_DEMO || 'true') === 'true'
};

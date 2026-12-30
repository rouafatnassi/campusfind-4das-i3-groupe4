const express = require('express');
const notificationRoutes = require('./routes/notification.routes');
const { store } = require('./store');
const { etatRabbit } = require('./consumer/notification.consumer');
const pkg = require('../package.json');

const app = express();
app.use(express.json());

// Sante et infos (atelier Observabilite, partie services non Spring).
// Meme format que Spring Boot Actuator : la Gateway et Eureka peuvent l'interroger.
function sante(req, res) {
  const stockageUp = store().disponible();
  const rabbitUp = etatRabbit().connecte;
  res.status(stockageUp ? 200 : 503).json({
    status: stockageUp ? 'UP' : 'DOWN',
    components: {
      stockage: { status: stockageUp ? 'UP' : 'DOWN', details: { type: store().nom } },
      rabbitmq: { status: rabbitUp ? 'UP' : 'DOWN' }
    }
  });
}
app.get(['/health', '/actuator/health'], sante);
app.get(['/info', '/actuator/info'], (req, res) => res.json({
  app: { name: 'notification-service', description: 'MS7 - Notification Service CampusFind', version: pkg.version }
}));
// Documentation OpenAPI (Swagger), lue par l'API Gateway : /notification/v3/api-docs
const openapi = require('./openapi');
app.get('/v3/api-docs', (req, res) => res.json(openapi));

app.get('/', (req, res) => res.json({ service: 'notification-service', api: '/api/notifications/me' }));

app.use('/api/notifications', notificationRoutes);

// Erreurs non prevues : reponse JSON propre
// eslint-disable-next-line no-unused-vars
app.use((err, req, res, next) => {
  console.error(err);
  res.status(err.status || 500).json({ message: err.status ? err.message : 'Erreur interne du Notification Service' });
});

module.exports = app;

// Publie un evenement de test dans RabbitMQ, comme le ferait Study Community.
// Usage : npm run publier-test -- 2        (2 = id du destinataire, par defaut "1")
const amqp = require('amqplib');
const crypto = require('node:crypto');
const { RABBITMQ_URL } = require('../src/config');

async function main() {
  const destinataire = process.argv[2] || '1';
  const connexion = await amqp.connect(RABBITMQ_URL);
  const canal = await connexion.createChannel();
  await canal.assertExchange('community.events', 'topic', { durable: true });

  const evenement = {
    eventId: crypto.randomUUID(),
    sourceService: 'study-community-service',
    eventType: 'NewGroupActivity',
    occurredAt: new Date().toISOString(),
    recipientIds: [destinataire],
    payload: {
      action: 'session.created',
      titre: 'Nouvelle séance de révision',
      contenu: 'Message de test publié par scripts/publier-evenement.js.',
      ressourceType: 'GROUPE',
      ressourceId: '1'
    }
  };
  canal.publish('community.events', 'community.activity.new', Buffer.from(JSON.stringify(evenement)),
    { persistent: true, contentType: 'application/json' });
  console.log('Evenement publie dans community.events (cle community.activity.new) :');
  console.log(JSON.stringify(evenement, null, 2));
  await canal.close();
  await connexion.close();
}

main().catch(e => { console.error('Publication impossible :', e.message); process.exit(1); });

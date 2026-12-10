'use strict';

const amqp = require('amqplib');

const EXCHANGE = 'campusfind.notification.events';
const QUEUE = 'campusfind.notification.s7.test';
const BINDING_KEY = 'community.#';

async function main() {
  const url = process.env.AMQP_URL;
  if (!url) {
    console.error('Définis AMQP_URL dans PowerShell avant de lancer le consommateur.');
    process.exitCode = 1;
    return;
  }

  const connection = await amqp.connect(url);
  const channel = await connection.createChannel();

  await channel.assertExchange(EXCHANGE, 'topic', { durable: true });
  await channel.assertQueue(QUEUE, { durable: true });
  await channel.bindQueue(QUEUE, EXCHANGE, BINDING_KEY);
  await channel.prefetch(10);

  console.log(`S7 prêt : ${QUEUE} écoute ${EXCHANGE} avec ${BINDING_KEY}`);

  await channel.consume(QUEUE, (message) => {
    if (!message) return;
    try {
      const data = JSON.parse(message.content.toString('utf8'));
      if (!data.eventId || !data.eventType || !data.recipientId) {
        throw new Error('Événement incomplet');
      }
      console.log('\n[REÇU]', JSON.stringify({
        routingKey: message.fields.routingKey,
        eventId: data.eventId,
        eventType: data.eventType,
        destinataire: data.recipientId,
        ressource: data.resourceId,
        date: data.occurredAt
      }, null, 2));
      channel.ack(message);
    } catch (error) {
      console.error('[MESSAGE INVALIDE] :', error.message);
      // Consommateur de validation uniquement : rejette les messages mal formés.
      // Le vrai Notification Service doit disposer d'une DLQ et de retries.
      channel.nack(message, false, false);
    }
  }, { noAck: false });

  const shutdown = async () => {
    console.log('\nArrêt du consommateur S7...');
    await channel.close().catch(() => {});
    await connection.close().catch(() => {});
    process.exit(0);
  };
  process.once('SIGINT', shutdown);
  process.once('SIGTERM', shutdown);
}

main().catch((error) => {
  console.error('Impossible de connecter le consommateur :', error.message);
  process.exitCode = 1;
});

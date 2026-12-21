const amqp = require('amqplib');
const { traiterEvenement } = require('../service/traitement.service');
const { ErreurContrat } = require('../domain/evenement');
const { store } = require('../store');
const { RABBITMQ_URL, NOTIFICATION_QUEUE, NOTIFICATION_DLQ, MAX_TENTATIVES, BINDINGS } = require('../config');

/**
 * Worker RabbitMQ : equivalent Node.js du @RabbitListener du TP.
 *
 * - notifications.queue : file durable, liee aux exchanges topic des producteurs
 *   (community.events pour MS5, reservation.events pour MS2).
 * - notifications.dlq   : file d'erreurs. Un message y arrive s'il est invalide
 *   ou s'il echoue encore apres MAX_TENTATIVES.
 * - Le message n'est acquitte (ack) qu'apres l'enregistrement dans MongoDB.
 */
let etat = { connecte: false };

function lireJson(msg) {
  try { return JSON.parse(msg.content.toString('utf8')); } catch { return undefined; }
}

async function demarrerConsommateur() {
  try {
    const connexion = await amqp.connect(RABBITMQ_URL);
    const canal = await connexion.createChannel();

    // Memes declarations que cote Java : files durables, exchanges topic durables
    await canal.assertQueue(NOTIFICATION_QUEUE, { durable: true });
    await canal.assertQueue(NOTIFICATION_DLQ, { durable: true });
    for (const { exchange, cle } of BINDINGS) {
      await canal.assertExchange(exchange, 'topic', { durable: true });
      await canal.bindQueue(NOTIFICATION_QUEUE, exchange, cle);
    }
    await canal.prefetch(10);
    etat = { connecte: true };
    console.log(`RabbitMQ : ecoute de "${NOTIFICATION_QUEUE}" (DLQ : "${NOTIFICATION_DLQ}")`);

    const versDlq = (msg, raison) => {
      canal.sendToQueue(NOTIFICATION_DLQ, msg.content, {
        persistent: true, contentType: 'application/json',
        headers: { ...msg.properties.headers, 'x-erreur': raison }
      });
      canal.ack(msg);
      console.error(`Message envoye dans la DLQ : ${raison}`);
    };

    await canal.consume(NOTIFICATION_QUEUE, async (msg) => {
      if (!msg) return;
      const evenement = lireJson(msg);
      if (evenement === undefined) return versDlq(msg, 'JSON invalide');

      // MongoDB arrete : on ne perd rien, le message reste dans la file et sera relu
      if (!store().disponible()) {
        console.error('Stockage indisponible : message remis dans la file dans 5 s');
        return setTimeout(() => canal.nack(msg, false, true), 5000);
      }

      try {
        const r = await traiterEvenement(evenement);
        console.log(`[${r.statut}] ${r.serviceSource ?? ''} ${r.typeEvenement ?? ''} ${r.evenementId}`
                    + ` : ${r.creees} notification(s) creee(s), ${r.ignorees} ignoree(s)`);
        canal.ack(msg);
      } catch (e) {
        if (e instanceof ErreurContrat) return versDlq(msg, `Contrat invalide : ${e.message}`);

        // Erreur temporaire : nouvelle tentative controlee, puis DLQ
        const tentatives = Number(msg.properties.headers?.['x-tentatives'] ?? 0) + 1;
        if (tentatives >= MAX_TENTATIVES) return versDlq(msg, `Echec apres ${tentatives} tentatives : ${e.message}`);
        console.error(`Erreur de traitement (tentative ${tentatives}/${MAX_TENTATIVES}) : ${e.message}`);
        setTimeout(() => {
          canal.sendToQueue(NOTIFICATION_QUEUE, msg.content, {
            persistent: true, contentType: 'application/json',
            headers: { ...msg.properties.headers, 'x-tentatives': tentatives }
          });
          canal.ack(msg);
        }, 2000 * tentatives);
      }
    });

    connexion.on('close', () => {
      etat = { connecte: false };
      console.error('Connexion RabbitMQ fermee, nouvelle tentative dans 5 s...');
      setTimeout(demarrerConsommateur, 5000);
    });
    connexion.on('error', e => console.error('Erreur RabbitMQ :', e.message));
  } catch (e) {
    etat = { connecte: false };
    console.error(`RabbitMQ indisponible (${e.message}), nouvelle tentative dans 5 s...`);
    setTimeout(demarrerConsommateur, 5000);
  }
}

module.exports = { demarrerConsommateur, etatRabbit: () => etat };


const amqp = require("amqplib");

const RABBITMQ_URL = "amqp://localhost";
const QUEUE_NAME = "annonceQueue";

async function demarrerConsumer() {
    try {
        // Connexion à RabbitMQ
        const connection = await amqp.connect(RABBITMQ_URL);

        console.log("Connecté à RabbitMQ !");

        // Création du canal
        const channel = await connection.createChannel();

        // Déclaration de la file durable
        await channel.assertQueue(QUEUE_NAME, {
            durable: true
        });

        console.log(`En attente des messages dans ${QUEUE_NAME}...`);

        // Réception des messages
        channel.consume(QUEUE_NAME, (message) => {
            if (message !== null) {
                const contenu = message.content.toString();

                console.log("\n Nouvelle notification reçue !");
                console.log("Événement :", contenu);

                // Confirmer la réception du message
                channel.ack(message);
            }
        });

    } catch (error) {
        console.error("Erreur Consumer RabbitMQ :", error.message);
    }
}

demarrerConsumer();


const http = require("node:http");

const users = {
    1: {
        id: 1,
        nom: "Miladi",
        prenom: "Oumayma",
        email: "oumayma@example.com"
    },
    2: {
        id: 2,
        nom: "Miladi",
        prenom: "Emna",
        email: "emnamiladi@example.com"
    }
};

const EUREKA_URL = "http://localhost:8761/eureka";
const INSTANCE_ID = "localhost:USER-MANAGEMENT:8099";

// Serveur HTTP du mock User Management
const server = http.createServer((req, res) => {
    const url = new URL(req.url, "http://localhost");

    function envoyer(status, data) {
        res.writeHead(status, {
            "Content-Type": "application/json; charset=utf-8"
        });
        res.end(JSON.stringify(data));
    }

    // Récupérer un utilisateur par son ID
    if (
        req.method === "GET" &&
        url.pathname.startsWith("/api/users/")
    ) {
        const id = Number(url.pathname.split("/").pop());
        const user = users[id];

        if (!user) {
            return envoyer(404, {
                message: "Utilisateur introuvable"
            });
        }

        return envoyer(200, user);
    }

    return envoyer(404, {
        message: "Endpoint introuvable"
    });
});

// Enregistrement du service dans Eureka
async function enregistrerDansEureka() {
    const instance = {
        instance: {
            instanceId: INSTANCE_ID,
            hostName: "localhost",
            app: "USER-MANAGEMENT",
            vipAddress: "USER-MANAGEMENT",
            secureVipAddress: "USER-MANAGEMENT",
            ipAddr: "127.0.0.1",
            status: "UP",
            port: {
                "$": 8099,
                "@enabled": "true"
            },
            securePort: {
                "$": 443,
                "@enabled": "false"
            },
            dataCenterInfo: {
                "@class": "com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo",
                name: "MyOwn"
            }
        }
    };

    try {
        const response = await fetch(
            `${EUREKA_URL}/apps/USER-MANAGEMENT`,
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                    "Accept": "application/json"
                },
                body: JSON.stringify(instance)
            }
        );

        if (response.status === 204 || response.ok) {
            console.log("USER-MANAGEMENT enregistré dans Eureka !");
        } else {
            console.log("Erreur Eureka :", response.status);
        }
    } catch (error) {
        console.log("Erreur d'enregistrement :", error.message);
    }
}

// Heartbeat toutes les 30 secondes
async function renouvelerDansEureka() {
    try {
        const response = await fetch(
            `${EUREKA_URL}/apps/USER-MANAGEMENT/${INSTANCE_ID}`,
            {
                method: "PUT",
                headers: {
                    "Accept": "application/json"
                }
            }
        );

        if (response.ok) {
            console.log("Heartbeat USER-MANAGEMENT envoyé !");
        } else {
            console.log("Erreur heartbeat :", response.status);
        }
    } catch (error) {
        console.log(
            "Erreur de communication avec Eureka :",
            error.message
        );
    }
}

// Désinscription du service à l'arrêt
async function supprimerDeEureka() {
    try {
        const response = await fetch(
            `${EUREKA_URL}/apps/USER-MANAGEMENT/${INSTANCE_ID}`,
            {
                method: "DELETE"
            }
        );

        console.log("Désinscription Eureka :", response.status);
    } catch (error) {
        console.log("Erreur de désinscription :", error.message);
    }
}

// Démarrage du serveur
server.listen(8099, "0.0.0.0", async () => {
    console.log("Mock User Management démarré sur le port 8099");

    await enregistrerDansEureka();

    setInterval(renouvelerDansEureka, 30000);
});

// Arrêt propre avec Ctrl + C
process.on("SIGINT", async () => {
    console.log("\nArrêt du Mock User Management...");

    await supprimerDeEureka();

    server.close(() => process.exit(0));
});

process.on("SIGTERM", async () => {
    await supprimerDeEureka();

    server.close(() => process.exit(0));
});

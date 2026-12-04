const http = require("node:http");

const server = http.createServer((req, res) => {
    const url = new URL(req.url, "http://localhost");

    function envoyer(status, data) {
        res.writeHead(status, {
            "Content-Type": "application/json; charset=utf-8"
        });

        res.end(JSON.stringify(data));
    }

    // Simulation de User Management
    if (
        req.method === "GET" &&
        url.pathname === "/api/users/1"
    ) {
        return envoyer(200, {
            id: 1,
            nom: "Roua"
        });
    }

    // Simulation de Room Reservation
    if (
        req.method === "GET" &&
        url.pathname === "/api/reservations/availability"
    ) {
        const salleId = Number(
            url.searchParams.get("salleId")
        );

        if (salleId !== 10 && salleId !== 20) {
            return envoyer(404, {
                message: "Salle introuvable"
            });
        }

        return envoyer(200, {
            salleId: salleId,
            disponible: salleId === 10
        });
    }

    return envoyer(404, {
        message: "Endpoint introuvable"
    });
});

server.listen(8099, "127.0.0.1", () => {
    console.log("Mock S6 démarré sur le port 8099");
});
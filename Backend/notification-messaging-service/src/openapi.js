// Documentation OpenAPI 3 du Notification Service (MS7), servie sur GET /v3/api-docs.
// L'API Gateway la publie dans son Swagger unifie (route /notification/v3/api-docs).
// Le serveur "/" fait passer "Try it out" par l'hote courant (la Gateway, port 8090).
const { CanalNotification, PrioriteNotification, StatutNotification, TypeNotification } = require('./domain/enums');
const pkg = require('../package.json');

const enTeteEtudiant = {
  name: 'X-Student-Id',
  in: 'header',
  required: true,
  description: "Id numerique de l'etudiant dans User Management (MS1). Ce sont ses notifications qui sont lues.",
  schema: { type: 'string', example: '1' }
};
const idNotification = {
  name: 'id', in: 'path', required: true,
  description: 'Id MongoDB de la notification', schema: { type: 'string' }
};
const erreur = { $ref: '#/components/schemas/Erreur' };
const reponse = (description, schema) => ({
  description,
  content: { 'application/json': { schema } }
});
const nonAuthentifie = reponse('Pas de jeton (Gateway) ou pas d\'entete X-Student-Id', erreur);
const introuvable = reponse('Notification introuvable pour cet etudiant', erreur);

module.exports = {
  openapi: '3.0.3',
  info: {
    title: 'CampusFind - Notification Service API (MS7)',
    version: pkg.version,
    description: 'Service partage Node.js + MongoDB. Il consomme notifications.queue (RabbitMQ) '
      + 'et chaque etudiant lit ses notifications et ses preferences.'
  },
  servers: [{ url: '/', description: 'Hote courant (API Gateway ou service)' }],
  security: [{ 'bearer-jwt': [] }],
  tags: [{ name: 'Notifications' }, { name: 'Preferences' }],
  paths: {
    '/api/notifications/me': {
      get: {
        tags: ['Notifications'],
        summary: 'Mes notifications (par defaut : toutes sauf les archivees)',
        parameters: [enTeteEtudiant, {
          name: 'statut', in: 'query', required: false,
          schema: { type: 'string', enum: Object.values(StatutNotification) }
        }],
        responses: {
          200: reponse('Liste des notifications', { type: 'array', items: { $ref: '#/components/schemas/Notification' } }),
          400: reponse('Statut inconnu', erreur),
          401: nonAuthentifie
        }
      }
    },
    '/api/notifications/me/unread-count': {
      get: {
        tags: ['Notifications'],
        summary: 'Nombre de notifications non lues (badge de la cloche)',
        parameters: [enTeteEtudiant],
        responses: {
          200: reponse('Compteur', { type: 'object', properties: { count: { type: 'integer', example: 3 } } }),
          401: nonAuthentifie
        }
      }
    },
    '/api/notifications/me/read-all': {
      patch: {
        tags: ['Notifications'],
        summary: 'Tout marquer comme lu',
        parameters: [enTeteEtudiant],
        responses: {
          200: reponse('Nombre de notifications modifiees', { type: 'object', properties: { modifiees: { type: 'integer' } } }),
          401: nonAuthentifie
        }
      }
    },
    '/api/notifications/{id}/read': {
      patch: {
        tags: ['Notifications'],
        summary: 'Marquer une notification comme lue',
        parameters: [enTeteEtudiant, idNotification],
        responses: {
          200: reponse('Notification modifiee', { $ref: '#/components/schemas/Notification' }),
          401: nonAuthentifie,
          404: introuvable
        }
      }
    },
    '/api/notifications/{id}/archive': {
      patch: {
        tags: ['Notifications'],
        summary: 'Archiver une notification',
        parameters: [enTeteEtudiant, idNotification],
        responses: {
          200: reponse('Notification archivee', { $ref: '#/components/schemas/Notification' }),
          401: nonAuthentifie,
          404: introuvable
        }
      }
    },
    '/api/notifications/preferences/me': {
      get: {
        tags: ['Preferences'],
        summary: 'Mes preferences de notification',
        parameters: [enTeteEtudiant],
        responses: {
          200: reponse('Preferences', { $ref: '#/components/schemas/Preferences' }),
          401: nonAuthentifie
        }
      },
      put: {
        tags: ['Preferences'],
        summary: 'Modifier mes preferences',
        parameters: [enTeteEtudiant],
        requestBody: {
          required: true,
          content: {
            'application/json': {
              schema: {
                type: 'object',
                required: ['canauxActifs', 'typesDesactives'],
                properties: {
                  canauxActifs: { type: 'array', items: { type: 'string', enum: Object.values(CanalNotification) } },
                  typesDesactives: { type: 'array', items: { type: 'string', enum: Object.values(TypeNotification) } }
                }
              },
              example: { canauxActifs: ['IN_APP'], typesDesactives: ['RESERVATION'] }
            }
          }
        },
        responses: {
          200: reponse('Preferences enregistrees', { $ref: '#/components/schemas/Preferences' }),
          400: reponse('Canal ou type inconnu', erreur),
          401: nonAuthentifie
        }
      }
    }
  },
  components: {
    securitySchemes: {
      'bearer-jwt': {
        type: 'http', scheme: 'bearer', bearerFormat: 'JWT',
        description: "Jeton d'acces Keycloak (realm user-management), verifie par l'API Gateway"
      }
    },
    schemas: {
      Notification: {
        type: 'object',
        properties: {
          id: { type: 'string' },
          destinataireId: { type: 'string' },
          evenementId: { type: 'string' },
          serviceSource: { type: 'string', example: 'study-community-service' },
          titre: { type: 'string' },
          contenu: { type: 'string' },
          type: { type: 'string', enum: Object.values(TypeNotification) },
          canal: { type: 'string', enum: Object.values(CanalNotification) },
          priorite: { type: 'string', enum: Object.values(PrioriteNotification) },
          statut: { type: 'string', enum: Object.values(StatutNotification) },
          ressourceType: { type: 'string', nullable: true },
          ressourceId: { type: 'string', nullable: true },
          creeLe: { type: 'string', format: 'date-time' },
          luLe: { type: 'string', format: 'date-time', nullable: true }
        }
      },
      Preferences: {
        type: 'object',
        properties: {
          utilisateurId: { type: 'string' },
          canauxActifs: { type: 'array', items: { type: 'string', enum: Object.values(CanalNotification) } },
          typesDesactives: { type: 'array', items: { type: 'string', enum: Object.values(TypeNotification) } },
          modifieLe: { type: 'string', format: 'date-time', nullable: true }
        }
      },
      Erreur: { type: 'object', properties: { message: { type: 'string' } } }
    }
  }
};

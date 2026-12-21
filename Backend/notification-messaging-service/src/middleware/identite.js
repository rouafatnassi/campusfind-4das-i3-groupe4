const { KEYCLOAK_JWKS_URL, KEYCLOAK_ISSUER, MODE_DEMO } = require('../config');

/**
 * Identifie l'etudiant qui appelle l'API (req.utilisateurId).
 *
 * 1. Keycloak : si KEYCLOAK_JWKS_URL est configure et qu'un jeton "Authorization: Bearer"
 *    est present, sa signature est verifiee avec les cles JWKS ; l'id est le claim "sub".
 * 2. Mode demo (avant l'integration Keycloak, comme Study Community) : entete X-Student-Id.
 */
let jwks = null;
let jose = null;

async function verifierJwt(jeton) {
  if (!jose) jose = await import('jose');
  if (!jwks) jwks = jose.createRemoteJWKSet(new URL(KEYCLOAK_JWKS_URL));
  const options = KEYCLOAK_ISSUER ? { issuer: KEYCLOAK_ISSUER } : {};
  const { payload } = await jose.jwtVerify(jeton, jwks, options);
  return payload.sub;
}

async function identite(req, res, next) {
  const auth = req.get('Authorization') || '';
  if (KEYCLOAK_JWKS_URL && auth.startsWith('Bearer ')) {
    try {
      req.utilisateurId = await verifierJwt(auth.slice(7));
      return next();
    } catch {
      return res.status(401).json({ message: 'Jeton Keycloak invalide ou expire' });
    }
  }

  const id = req.get('X-Student-Id');
  if (MODE_DEMO && id && /^[A-Za-z0-9_@.:-]{1,100}$/.test(id)) {
    req.utilisateurId = id;
    return next();
  }
  return res.status(401).json({ message: 'Authentification requise (jeton Keycloak ou entete X-Student-Id en mode demo)' });
}

module.exports = { identite };

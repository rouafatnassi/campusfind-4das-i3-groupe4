import Keycloak from 'keycloak-js';

/** Configuration Keycloak : meme realm que la Gateway et les microservices. */
export const keycloak = new Keycloak({
  url: 'http://localhost:8180',
  realm: 'user-management',
  clientId: 'user-management-client'
});

/** A appeler avant le demarrage d'Angular (les pages publiques restent accessibles si Keycloak est arrete). */
export async function initAuth(): Promise<void> {
  try {
    await keycloak.init({
      onLoad: 'check-sso',
      pkceMethod: 'S256',
      checkLoginIframe: false,
      silentCheckSsoRedirectUri: `${location.origin}/assets/silent-check-sso.html`,
      silentCheckSsoFallback: false
    });
  } catch (e) {
    console.error('Keycloak indisponible', e);
  }
}

const retour = () => `${location.origin}/connexion`;
export const seConnecter = () => keycloak.login({ redirectUri: retour() });
export const sInscrire = () => keycloak.register({ redirectUri: retour() });
export const seDeconnecter = () => keycloak.logout({ redirectUri: location.origin });

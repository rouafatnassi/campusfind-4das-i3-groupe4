package study_community_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

import study_community_service.dto.UtilisateurDto;

/**
 * Client OpenFeign vers MS1 User Management, AVEC LE JETON DE L'UTILISATEUR.
 *
 * GET http://user-management-service/api/users/me renvoie le profil (et l'id numerique)
 * de la personne connectee. Study Community s'en sert pour savoir QUI fait l'action a partir
 * du jeton Keycloak, au lieu de faire confiance a un entete envoye par le navigateur.
 *
 * contextId : deuxieme client Feign vers le meme service (le premier, UserManagementClient,
 * utilise le jeton technique de Study Community). Pas de KeycloakFeignConfig ici :
 * c'est le jeton de l'utilisateur qui est transmis tel quel.
 */
@FeignClient(name = "user-management-service", contextId = "userProfileClient")
public interface UserProfileClient {

    @GetMapping("/api/users/me")
    UtilisateurDto moi(@RequestHeader("Authorization") String authorization);
}

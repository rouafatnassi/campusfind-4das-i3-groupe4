package study_community_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import study_community_service.dto.UtilisateurDto;
import study_community_service.security.KeycloakFeignConfig;

/**
 * Client OpenFeign vers MS1 User Management (atelier 3).
 *
 * name = nom du service dans Eureka : AUCUNE URL ni port ecrit en dur.
 * Feign construit : GET http://user-management-service/api/users/{id}
 * puis Spring Cloud LoadBalancer remplace le nom par l'adresse d'une instance.
 *
 * MS1 exige un jeton Keycloak : KeycloakFeignConfig l'ajoute quand
 * community.keycloak.enabled=true (meme methode que Room Reservation et Lost & Found).
 */
@FeignClient(name = "user-management-service", configuration = KeycloakFeignConfig.class)
public interface UserManagementClient {

    @GetMapping("/api/users/{id}")
    UtilisateurDto getUtilisateur(@PathVariable("id") String id);
}

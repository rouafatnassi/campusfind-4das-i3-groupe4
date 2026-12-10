package study_community_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import study_community_service.dto.EtudiantDto;

/**
 * Client OpenFeign vers MS1 User Management (atelier 3).
 *
 * name = nom du service dans Eureka : AUCUNE URL ni port ecrit en dur.
 * Feign construit : GET http://USER-MANAGEMENT-SERVICE/internal/users/{id}
 * puis Spring Cloud LoadBalancer remplace le nom par l'adresse d'une instance.
 *
 * Endpoint pris dans ArchitectureGlobale : "REST : GET /internal/users/{id}".
 */
@FeignClient(name = "user-management-service")
public interface UserManagementClient {

    @GetMapping("/internal/users/{id}")
    EtudiantDto getEtudiantById(@PathVariable("id") String id);
}

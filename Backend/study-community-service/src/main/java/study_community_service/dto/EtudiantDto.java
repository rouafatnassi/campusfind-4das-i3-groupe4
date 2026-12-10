package study_community_service.dto;

/**
 * DTO distant : reprend exactement les cles du JSON renvoye par MS1.
 * etudiantId est un String dans le diagramme de classes, donc id est un String ici.
 * A ajuster si MS1 (Ahmed) renvoie d'autres champs.
 */
public record EtudiantDto(String id, String nom) {
}

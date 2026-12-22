package study_community_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import study_community_service.domain.AdhesionGroupe;
import study_community_service.domain.StatutAdhesion;
import java.util.List;
import java.util.Optional;

public interface AdhesionRepository extends JpaRepository<AdhesionGroupe, Long> {
    Optional<AdhesionGroupe> findByGroupeIdAndEtudiantId(Long groupeId, String etudiantId);
    long countByGroupeIdAndStatut(Long groupeId, StatutAdhesion statut);
    List<AdhesionGroupe> findByGroupeIdOrderByDemandeLeAsc(Long groupeId);
    List<AdhesionGroupe> findByEtudiantIdAndStatut(String etudiantId, StatutAdhesion statut);
    List<AdhesionGroupe> findByGroupeIdAndStatut(Long groupeId, StatutAdhesion statut);
    void deleteByGroupeId(Long groupeId);
}

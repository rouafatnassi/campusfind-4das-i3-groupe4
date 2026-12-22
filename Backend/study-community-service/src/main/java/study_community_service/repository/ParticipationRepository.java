package study_community_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import study_community_service.domain.ParticipationSeance;
import study_community_service.domain.StatutParticipation;
import java.util.List;
import java.util.Optional;

public interface ParticipationRepository extends JpaRepository<ParticipationSeance, Long> {
    Optional<ParticipationSeance> findBySeanceIdAndEtudiantId(Long seanceId, String etudiantId);
    long countBySeanceIdAndStatut(Long seanceId, StatutParticipation statut);
    List<ParticipationSeance> findBySeanceIdOrderByInscritLeAsc(Long seanceId);
    void deleteBySeanceId(Long seanceId);
}

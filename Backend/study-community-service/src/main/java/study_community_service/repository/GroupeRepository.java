package study_community_service.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import study_community_service.domain.GroupeEtude;
import study_community_service.domain.StatutGroupe;
import java.util.List;
import java.util.Optional;

public interface GroupeRepository extends JpaRepository<GroupeEtude, Long> {
    List<GroupeEtude> findByStatutOrderByCreeLeDesc(StatutGroupe statut);
    List<GroupeEtude> findAllByOrderByCreeLeDesc();
    boolean existsByMatiereId(Long matiereId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from GroupeEtude g where g.id = :id")
    Optional<GroupeEtude> verrouiller(@Param("id") Long id);
}

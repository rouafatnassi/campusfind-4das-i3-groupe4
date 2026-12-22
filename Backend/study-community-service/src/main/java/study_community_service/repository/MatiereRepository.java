package study_community_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import study_community_service.domain.Matiere;
import java.util.List;

public interface MatiereRepository extends JpaRepository<Matiere, Long> {
    List<Matiere> findByActiveTrueOrderByNomAsc();
    boolean existsByCodeIgnoreCase(String code);
}

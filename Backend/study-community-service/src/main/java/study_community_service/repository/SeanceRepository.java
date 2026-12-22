package study_community_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import study_community_service.domain.SeanceRevision;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface SeanceRepository extends JpaRepository<SeanceRevision, Long> {
    List<SeanceRevision> findByGroupeIdOrderByDebutAsc(Long groupeId);
    List<SeanceRevision> findByGroupeIdInOrderByDebutAsc(List<Long> groupeIds);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SeanceRevision s where s.id = :id")
    Optional<SeanceRevision> verrouiller(@Param("id") Long id);
}

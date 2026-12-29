package tn.esprit.usermanagement.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.usermanagement.domain.User;

public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    boolean existsByPseudoIgnoreCase(String pseudo);
    boolean existsByPseudoIgnoreCaseAndIdNot(String pseudo, Long id);
    Optional<User> findByKeycloakId(String keycloakId);
    Optional<User> findByEmailIgnoreCase(String email);
}

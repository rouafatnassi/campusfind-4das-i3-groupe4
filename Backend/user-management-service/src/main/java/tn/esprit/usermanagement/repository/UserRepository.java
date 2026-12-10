package tn.esprit.usermanagement.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.usermanagement.domain.User;

public interface UserRepository extends JpaRepository<User, Long> {
    @Query("select user.id from User user where user.id = :id")
    Optional<Long> findUserId(@Param("id") Long id);

    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    boolean existsByPseudoIgnoreCase(String pseudo);
    boolean existsByPseudoIgnoreCaseAndIdNot(String pseudo, Long id);
    Optional<User> findByEmailIgnoreCase(String email);
}

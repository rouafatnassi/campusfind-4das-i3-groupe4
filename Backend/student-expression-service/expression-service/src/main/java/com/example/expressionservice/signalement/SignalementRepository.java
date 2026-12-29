package com.example.expressionservice.signalement;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SignalementRepository extends JpaRepository<Signalement, Long> {

    Page<Signalement> findAllByOrderByDateCreationDesc(Pageable pageable);
}

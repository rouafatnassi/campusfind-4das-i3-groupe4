package com.example.expressionservice.reaction;

import com.example.expressionservice.publication.Publication;
import com.example.expressionservice.publication.PublicationNotFoundException;
import com.example.expressionservice.publication.PublicationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReactionService {

    private final ReactionRepository reactionRepository;
    private final PublicationRepository publicationRepository;

    public ReactionService(ReactionRepository reactionRepository, PublicationRepository publicationRepository) {
        this.reactionRepository = reactionRepository;
        this.publicationRepository = publicationRepository;
    }

    public Reaction create(Long publicationId, Integer utilisateurId, ReactionType type) {
        Publication publication = findVisiblePublication(publicationId);
        if (reactionRepository.findByPublication_IdAndUtilisateurId(publicationId, utilisateurId).isPresent()) {
            throw new ReactionConflictException(publicationId, utilisateurId);
        }
        return reactionRepository.save(new Reaction(publication, utilisateurId, type));
    }

    public Reaction update(Long publicationId, Integer utilisateurId, ReactionType type) {
        findVisiblePublication(publicationId);
        Reaction reaction = reactionRepository.findByPublication_IdAndUtilisateurId(publicationId, utilisateurId)
                .orElseThrow(() -> new ReactionNotFoundException(publicationId, utilisateurId));
        reaction.setType(type);
        return reactionRepository.save(reaction);
    }

    @Transactional(readOnly = true)
    public Page<Reaction> findAll(Long publicationId, Pageable pageable) {
        findVisiblePublication(publicationId);
        return reactionRepository.findAllByPublication_IdOrderByDateCreationDesc(publicationId, pageable);
    }

    public void delete(Long publicationId, Integer utilisateurId) {
        findVisiblePublication(publicationId);
        if (reactionRepository.findByPublication_IdAndUtilisateurId(publicationId, utilisateurId).isEmpty()) {
            throw new ReactionNotFoundException(publicationId, utilisateurId);
        }
        reactionRepository.deleteByPublication_IdAndUtilisateurId(publicationId, utilisateurId);
    }

    private Publication findVisiblePublication(Long publicationId) {
        return publicationRepository.findByIdAndStatut(publicationId, "PUBLISHED")
                .orElseThrow(() -> new PublicationNotFoundException(publicationId));
    }
}

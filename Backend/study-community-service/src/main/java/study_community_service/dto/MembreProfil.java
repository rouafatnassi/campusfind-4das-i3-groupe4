package study_community_service.dto;

import study_community_service.domain.AdhesionGroupe;

/** Adhesion locale (PostgreSQL) enrichie avec le profil recupere chez MS1 par OpenFeign. */
public record MembreProfil(AdhesionGroupe adhesion, EtudiantDto profil) {
}

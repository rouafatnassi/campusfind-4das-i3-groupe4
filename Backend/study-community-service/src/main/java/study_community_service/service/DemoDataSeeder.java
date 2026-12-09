package study_community_service.service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import study_community_service.api.Requests.*;
import study_community_service.domain.*;
import study_community_service.repository.MatiereRepository;
import java.time.LocalDateTime;

@Configuration
@Profile("demo")
public class DemoDataSeeder {
    @Bean
    CommandLineRunner seedCommunity(CommunityService community, SeanceService sessions,
                                    MatiereRepository matieres) {
        return args -> {
            if (matieres.count() > 0) return;
            var java = community.ajouterMatiere(new MatiereCreate("JAVA", "Programmation Java", "4DAS"));
            var cloud = community.ajouterMatiere(new MatiereCreate("CLOUD", "Architecture Cloud", "4DAS"));
            var bd = community.ajouterMatiere(new MatiereCreate("BD", "Bases de données", "3DAS"));
            var groupe = community.creer(new GroupeCreate(java.getId(), "Java & Spring Boot",
                    "On avance ensemble sur les TP, les API REST et les microservices.",
                    18, VisibiliteGroupe.PUBLIC), "roua.fatnassi");
            community.envoyer(groupe.groupe().getId(), "roua.fatnassi",
                    new MessageCreate("Bienvenue ! Présentez-vous et partagez vos objectifs de révision ✨"));
            community.rejoindre(groupe.groupe().getId(), "amine.benali");
            community.envoyer(groupe.groupe().getId(), "amine.benali",
                    new MessageCreate("Salut ! Je peux aider sur Spring Data JPA 👋"));
            sessions.creer(new SeanceCreate(groupe.groupe().getId(), "Révision Spring Boot",
                    "Annotations JPA, REST et validation des endpoints.",
                    LocalDateTime.now().plusDays(2).withHour(14).withMinute(0),
                    LocalDateTime.now().plusDays(2).withHour(16).withMinute(0),
                    ModeSeance.EN_LIGNE, null, "https://meet.google.com/", 12), "roua.fatnassi");
            community.creer(new GroupeCreate(cloud.getId(), "Cloud & microservices",
                    "Préparation des validations, architecture distribuée et Docker.",
                    15, VisibiliteGroupe.PUBLIC), "sarra.trabelsi");
            community.creer(new GroupeCreate(bd.getId(), "Club PostgreSQL",
                    "Exercices SQL, index et optimisation des requêtes.",
                    8, VisibiliteGroupe.PRIVE), "amine.benali");
        };
    }
}

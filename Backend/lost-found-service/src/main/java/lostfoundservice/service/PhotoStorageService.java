
package lostfoundservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class PhotoStorageService {

    @Value("${app.upload.dir:uploads/annonces}")
    private String uploadDir;

    public List<String> enregistrerPhotos(
            Integer idAnnonce,
            List<MultipartFile> photos) {

        List<String> chemins = new ArrayList<>();

        if (photos == null || photos.isEmpty()) {
            return chemins;
        }

        Path dossier = Paths.get(uploadDir)
                .toAbsolutePath()
                .normalize()
                .resolve("annonce-" + idAnnonce);

        try {
            Files.createDirectories(dossier);

            for (MultipartFile photo : photos) {

                if (photo == null || photo.isEmpty()) {
                    continue;
                }

                // Vérifier le type de fichier
                String type = photo.getContentType();

                if (type == null ||
                        !List.of(
                                "image/jpeg",
                                "image/png",
                                "image/webp",
                                "image/gif"
                        ).contains(type)) {

                    throw new IllegalArgumentException(
                            "Format d'image non accepté."
                    );
                }

                // Vérifier la taille : maximum 5 Mo
                if (photo.getSize() > 5 * 1024 * 1024) {
                    throw new IllegalArgumentException(
                            "Chaque image ne doit pas dépasser 5 Mo."
                    );
                }

                // Déterminer l'extension
                String extension = switch (type) {
                    case "image/jpeg" -> ".jpg";
                    case "image/png" -> ".png";
                    case "image/webp" -> ".webp";
                    case "image/gif" -> ".gif";
                    default -> throw new IllegalArgumentException(
                            "Format d'image non accepté."
                    );
                };

                // Générer un nom unique
                String nomFichier = UUID.randomUUID() + extension;

                Path destination = dossier.resolve(nomFichier)
                        .normalize();

                if (!destination.startsWith(dossier)) {
                    throw new IllegalArgumentException(
                            "Chemin de fichier invalide."
                    );
                }

                // Enregistrer la photo sur le disque
                Files.copy(
                        photo.getInputStream(),
                        destination,
                        StandardCopyOption.REPLACE_EXISTING
                );

                // Conserver le chemin pour PostgreSQL
                chemins.add(
                        "/uploads/annonces/annonce-" +
                                idAnnonce + "/" + nomFichier
                );
            }

            return chemins;

        } catch (IOException e) {
            throw new RuntimeException(
                    "Erreur lors de l'enregistrement des photos.",
                    e
            );
        }
    }
}

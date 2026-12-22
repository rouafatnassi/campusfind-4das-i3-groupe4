package tn.campusfind.campusissues.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.storage")
public record StorageProperties(String photosDir, String publicBaseUrl) {
}

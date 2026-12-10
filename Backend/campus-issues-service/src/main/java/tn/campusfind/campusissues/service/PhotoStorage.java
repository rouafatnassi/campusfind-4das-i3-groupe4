package tn.campusfind.campusissues.service;

import tn.campusfind.campusissues.config.StorageProperties;
import tn.campusfind.campusissues.exception.ApiException;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class PhotoStorage {

	private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
			"image/jpeg", ".jpg",
			"image/jpg", ".jpg",
			"image/png", ".png",
			"image/webp", ".webp",
			"image/gif", ".gif"
	);

	private final Path rootDir;
	private final String publicBaseUrl;

	public PhotoStorage(StorageProperties properties) {
		this.rootDir = Path.of(properties.photosDir()).toAbsolutePath().normalize();
		String base = properties.publicBaseUrl();
		this.publicBaseUrl = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
	}

	public String store(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Photo file is required");
		}
		String extension = resolveExtension(file);
		String fileName = UUID.randomUUID() + extension;
		Path target = resolveSafe(fileName);
		try {
			Files.createDirectories(rootDir);
			try (InputStream in = file.getInputStream()) {
				Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
			}
			return publicBaseUrl + "/" + fileName;
		} catch (IOException ex) {
			throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store photo");
		}
	}

	public Resource load(String fileName) {
		Path target = resolveSafe(fileName);
		if (!Files.isRegularFile(target) || !Files.isReadable(target)) {
			throw new ApiException(HttpStatus.NOT_FOUND, "Photo not found");
		}
		try {
			return new UrlResource(target.toUri());
		} catch (MalformedURLException ex) {
			throw new ApiException(HttpStatus.NOT_FOUND, "Photo not found");
		}
	}

	public MediaType mediaType(String fileName) {
		String lower = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
		if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
			return MediaType.IMAGE_JPEG;
		}
		if (lower.endsWith(".png")) {
			return MediaType.IMAGE_PNG;
		}
		if (lower.endsWith(".gif")) {
			return MediaType.IMAGE_GIF;
		}
		if (lower.endsWith(".webp")) {
			return MediaType.parseMediaType("image/webp");
		}
		return MediaType.APPLICATION_OCTET_STREAM;
	}

	public void deleteIfLocal(String imageUrl) {
		if (imageUrl == null) {
			return;
		}
		String prefix = publicBaseUrl + "/";
		if (!imageUrl.startsWith(prefix)) {
			return;
		}
		String fileName = imageUrl.substring(prefix.length());
		if (fileName.isBlank() || fileName.contains("/") || fileName.contains("\\")) {
			return;
		}
		try {
			Path target = rootDir.resolve(fileName).normalize();
			if (target.startsWith(rootDir)) {
				Files.deleteIfExists(target);
			}
		} catch (IOException ignored) {
		}
	}

	private Path resolveSafe(String fileName) {
		if (fileName == null || fileName.isBlank()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid file name");
		}
		Path resolved = rootDir.resolve(fileName).normalize();
		if (!resolved.startsWith(rootDir) || !resolved.getParent().equals(rootDir)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid file path");
		}
		return resolved;
	}

	private String resolveExtension(MultipartFile file) {
		String contentType = file.getContentType();
		if (contentType != null) {
			String mapped = ALLOWED_CONTENT_TYPES.get(contentType.toLowerCase(Locale.ROOT));
			if (mapped != null) {
				return mapped;
			}
		}
		String original = file.getOriginalFilename();
		if (original != null) {
			String lower = original.toLowerCase(Locale.ROOT);
			if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
				return ".jpg";
			}
			if (lower.endsWith(".png")) {
				return ".png";
			}
			if (lower.endsWith(".webp")) {
				return ".webp";
			}
			if (lower.endsWith(".gif")) {
				return ".gif";
			}
		}
		throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported image format; allowed: JPEG, PNG, WEBP, GIF");
	}
}

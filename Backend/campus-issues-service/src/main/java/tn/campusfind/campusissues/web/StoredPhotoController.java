package tn.campusfind.campusissues.web;

import tn.campusfind.campusissues.service.PhotoStorage;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/issues/photos/files")
@Tag(name = "Issue photos")
@SecurityRequirement(name = "bearer-jwt")
public class StoredPhotoController {

	private final PhotoStorage photoStorage;

	public StoredPhotoController(PhotoStorage photoStorage) {
		this.photoStorage = photoStorage;
	}

	@GetMapping("/{fileName}")
	public ResponseEntity<Resource> download(@PathVariable String fileName) {
		Resource resource = photoStorage.load(fileName);
		return ResponseEntity.ok()
				.contentType(photoStorage.mediaType(fileName))
				.body(resource);
	}
}

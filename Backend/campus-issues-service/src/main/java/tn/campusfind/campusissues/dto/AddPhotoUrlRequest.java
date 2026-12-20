package tn.campusfind.campusissues.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddPhotoUrlRequest(
		@NotBlank @Size(max = 1000) String imageUrl
) {
}

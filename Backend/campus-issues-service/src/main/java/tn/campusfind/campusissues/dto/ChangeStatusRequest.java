package tn.campusfind.campusissues.dto;

import tn.campusfind.campusissues.domain.IssueStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangeStatusRequest(
		@NotNull IssueStatus status,
		@NotBlank @Size(max = 1000) String note
) {
}

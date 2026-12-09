package io.github.gracegrc.regulatoryapi.domain.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record RegulatoryFileContentRequestDto(
		@NotBlank String objectKey,
		@NotBlank @Size(max = 255) String contentType,
		@NotNull @Positive Long sizeBytes,
		@NotNull @Pattern(regexp = "[0-9a-f]{64}") String sha256,
		@NotBlank @Size(max = 255) String originalFileName,
		@NotNull @Pattern(regexp = "UPLOAD|FETCH") String acquisitionMethod,
		@NotBlank @Size(max = 255) String storedBy) {
}

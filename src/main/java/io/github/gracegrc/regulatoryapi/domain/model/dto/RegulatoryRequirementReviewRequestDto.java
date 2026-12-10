package io.github.gracegrc.regulatoryapi.domain.model.dto;

import io.github.gracegrc.regulatoryapi.domain.model.entity.ReviewStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegulatoryRequirementReviewRequestDto(
		@NotNull ReviewStatus status,
		@NotBlank @Size(max = 255) String reviewedBy,
		@Size(max = 2000) String comment) {
}

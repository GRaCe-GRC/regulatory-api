package io.github.gracegrc.regulatoryapi.domain.mapper;

import io.github.gracegrc.regulatoryapi.domain.model.dto.RegulatoryRequirementRequestDto;
import io.github.gracegrc.regulatoryapi.domain.model.dto.RegulatoryRequirementResponseDto;
import io.github.gracegrc.regulatoryapi.domain.model.dto.RegulatoryRequirementReviewRequestDto;
import io.github.gracegrc.regulatoryapi.domain.model.dto.RegulatoryRequirementUpdateRequestDto;
import io.github.gracegrc.regulatoryapi.domain.model.entity.RequirementEntity;
import io.github.gracegrc.regulatoryapi.domain.model.entity.ReviewStatus;
import java.time.Instant;

public final class RegulatoryRequirementMapper {

	private RegulatoryRequirementMapper() {
	}

	public static RequirementEntity toEntity(RegulatoryRequirementRequestDto request, ReviewStatus status,
			Instant createdAt) {
		return new RequirementEntity(null, request.fileId(), request.parentRequirementId(), request.provisionRef(),
				request.heading(), request.text(), status, null, null, null, createdAt, request.createdBy());
	}

	public static RequirementEntity toEntity(RequirementEntity existing, RegulatoryRequirementUpdateRequestDto request) {
		return new RequirementEntity(existing.id(), existing.fileId(), existing.parentRequirementId(),
				request.provisionRef(), request.heading(), request.text(), existing.status(), existing.reviewedBy(),
				existing.reviewedAt(), existing.reviewComment(), existing.createdAt(), existing.createdBy());
	}

	public static RequirementEntity toEntity(RequirementEntity existing, RegulatoryRequirementReviewRequestDto request,
			Instant reviewedAt) {
		return new RequirementEntity(existing.id(), existing.fileId(), existing.parentRequirementId(),
				existing.provisionRef(), existing.heading(), existing.text(), request.status(), request.reviewedBy(),
				reviewedAt, request.comment(), existing.createdAt(), existing.createdBy());
	}

	public static RegulatoryRequirementResponseDto toResponseDto(RequirementEntity entity) {
		return new RegulatoryRequirementResponseDto(entity.id(), entity.fileId(), entity.parentRequirementId(),
				entity.provisionRef(), entity.heading(), entity.text(), entity.status(), entity.reviewedBy(),
				entity.reviewedAt(), entity.reviewComment(), entity.createdAt(), entity.createdBy());
	}

}

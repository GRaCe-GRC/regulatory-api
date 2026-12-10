package io.github.gracegrc.regulatoryapi.domain.model.exception;

import io.github.gracegrc.regulatoryapi.domain.model.entity.ReviewStatus;
import java.util.UUID;

public class RequirementStatusUnchangedException extends RuntimeException {

	public RequirementStatusUnchangedException(UUID id, ReviewStatus status) {
		super("Requirement " + id + " is already " + status + ".");
	}

}

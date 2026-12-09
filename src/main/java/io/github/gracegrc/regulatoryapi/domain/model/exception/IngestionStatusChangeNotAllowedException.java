package io.github.gracegrc.regulatoryapi.domain.model.exception;

import io.github.gracegrc.regulatoryapi.domain.model.entity.IngestionStatus;
import java.util.UUID;

public class IngestionStatusChangeNotAllowedException extends RuntimeException {

	public IngestionStatusChangeNotAllowedException(UUID id, IngestionStatus from, IngestionStatus to) {
		super("File " + id + " cannot change its ingestion status from " + from + " to " + to + ".");
	}

}

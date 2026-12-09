package io.github.gracegrc.regulatoryapi.domain.controller;

import io.github.gracegrc.regulatoryapi.domain.model.exception.AuthorityAlreadyExistsException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.AuthorityHasFrameworksException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.AuthorityNotFoundException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.FileHasOtherContentException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.FileHasRequirementsException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.FileNotFoundException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.FrameworkAlreadyExistsException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.FrameworkHasFilesException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.FrameworkNotFoundException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.IngestionStatusChangeNotAllowedException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.ObjectKeyAlreadyExistsException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.ParentRequirementInAnotherFileException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.RequirementAlreadyExistsException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.RequirementHasChildrenException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.RequirementNotFoundException;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler({ AuthorityNotFoundException.class, FrameworkNotFoundException.class,
			FileNotFoundException.class, RequirementNotFoundException.class })
	public ProblemDetail handleNotFound(RuntimeException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	@ExceptionHandler({ AuthorityAlreadyExistsException.class, FrameworkAlreadyExistsException.class,
			RequirementAlreadyExistsException.class, AuthorityHasFrameworksException.class,
			FrameworkHasFilesException.class, FileHasRequirementsException.class,
			RequirementHasChildrenException.class, FileHasOtherContentException.class,
			ObjectKeyAlreadyExistsException.class, IngestionStatusChangeNotAllowedException.class })
	public ProblemDetail handleConflict(RuntimeException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
	}

	@ExceptionHandler(ParentRequirementInAnotherFileException.class)
	public ProblemDetail handleBadRequest(ParentRequirementInAnotherFileException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = ex.getBody();
		Map<String, String> errors = ex.getBindingResult()
			.getFieldErrors()
			.stream()
			.collect(Collectors.toMap(FieldError::getField, error -> String.valueOf(error.getDefaultMessage()),
					(first, second) -> first));
		problem.setProperty("errors", errors);
		return handleExceptionInternal(ex, problem, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		ResponseEntity<Object> response = super.handleTypeMismatch(ex, headers, status, request);
		if (ex instanceof MethodArgumentTypeMismatchException mismatch && mismatch.getRequiredType() != null
				&& mismatch.getRequiredType().isEnum() && response != null
				&& response.getBody() instanceof ProblemDetail problem) {
			String values = Arrays.stream(mismatch.getRequiredType().getEnumConstants())
				.map(constant -> ((Enum<?>) constant).name())
				.collect(Collectors.joining(", "));
			problem.setProperty("errors", Map.of(mismatch.getName(), "must be one of " + values));
		}
		return response;
	}

}

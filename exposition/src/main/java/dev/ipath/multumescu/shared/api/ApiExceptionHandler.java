package dev.ipath.multumescu.shared.api;

import dev.ipath.multumescu.listing.application.ListingNotFoundException;
import dev.ipath.multumescu.listing.application.ListingVersionException;
import dev.ipath.multumescu.listing.application.ListingConflictException;
import dev.ipath.multumescu.listing.application.ListingOwnershipException;
import dev.ipath.multumescu.listing.application.InvalidListingPhotoException;
import dev.ipath.multumescu.listing.application.ListingPhotoNotFoundException;
import dev.ipath.multumescu.reservation.ReservationRequestException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    public record FieldViolation(String field, String message) { }

    @ExceptionHandler(ReservationRequestException.class)
    ProblemDetail reservationRequest(ReservationRequestException exception) {
        HttpStatus status = switch (exception.reason()) {
            case INVALID -> HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case CONFLICT -> HttpStatus.CONFLICT;
        };
        return ProblemDetail.forStatusAndDetail(status, exception.getMessage());
    }

    @ExceptionHandler(dev.ipath.multumescu.account.IncompletePublishingProfileException.class)
    ProblemDetail incompletePublishingProfile() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Completează numele, prenumele și e-mailul înainte de publicare.");
    }

    @ExceptionHandler(dev.ipath.multumescu.listing.application.InvalidListingPriceException.class)
    ProblemDetail invalidListingPrice(dev.ipath.multumescu.listing.application.InvalidListingPriceException exception) {
        String message = "Alege o valoare permisă în mulțumescuri: " + exception.allowedValues() + ".";
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message);
        problem.setProperty("errors", List.of(new FieldViolation("priceCredits", message)));
        problem.setProperty("allowedPrices", exception.allowedValues());
        return problem;
    }

    @ExceptionHandler(ListingNotFoundException.class)
    ProblemDetail notFound(ListingNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(ListingVersionException.class)
    ProblemDetail staleVersion(Exception exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PRECONDITION_FAILED,
                "The listing has changed. Retrieve it again before retrying.");
    }

    @ExceptionHandler(InvalidListingPhotoException.class)
    ProblemDetail invalidPhoto(InvalidListingPhotoException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(ListingPhotoNotFoundException.class)
    ProblemDetail missingPhoto() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Photo not found.");
    }

    @ExceptionHandler(ListingOwnershipException.class)
    ProblemDetail forbidden() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Only the listing owner can modify it.");
    }

    @ExceptionHandler(ListingConflictException.class)
    ProblemDetail conflict(ListingConflictException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "The operation conflicts with stored data.");
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "Request parameter validation failed.");
        var violations = exception.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream().map(error ->
                        new FieldViolation(result.getMethodParameter().getParameterName(), error.getDefaultMessage())))
                .toList();
        problem.setProperty("errors", violations);
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "Request validation failed.");
        List<FieldViolation> violations = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldViolation(error.getField(), error.getDefaultMessage())).toList();
        problem.setProperty("errors", violations);
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(exception,
                ProblemDetail.forStatusAndDetail(status, "Malformed JSON or invalid field value."),
                headers, status, request);
    }

    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    ProblemDetail responseStatus(org.springframework.web.server.ResponseStatusException exception) {
        return exception.getBody();
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail unexpected(Exception exception) {
        LOG.error("Unexpected API error", exception);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred.");
    }
}

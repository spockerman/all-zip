package br.com.all.zip.infrastructure.adapter.in.web;

import br.com.all.zip.domain.addressnumber.LocationNotFoundException;
import br.com.all.zip.domain.exception.CityNotFoundException;
import br.com.all.zip.domain.exception.StateNotFoundException;
import br.com.all.zip.domain.geo.NothingNearbyException;
import br.com.all.zip.domain.viaCep.ViaCepUnavailableException;
import br.com.all.zip.domain.zipcode.InvalidZipCodeException;
import br.com.all.zip.domain.zipcode.ZipCodeNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Erros no formato application/problem+json (RFC 9457).
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({ZipCodeNotFoundException.class, CityNotFoundException.class, StateNotFoundException.class,
            NothingNearbyException.class, LocationNotFoundException.class})
    ProblemDetail notFound(RuntimeException e) {
        return problem(HttpStatus.NOT_FOUND, "Not found", e.getMessage());
    }

    @ExceptionHandler({InvalidZipCodeException.class, IllegalArgumentException.class,
            MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    ProblemDetail badRequest(Exception e) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid request", e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail unreadableBody(HttpMessageNotReadableException e) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid request", "The request body is not valid JSON for this route.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail conflict(DataIntegrityViolationException e) {
        return problem(HttpStatus.CONFLICT, "Conflict", "The data conflicts with an existing record or reference.");
    }

    @ExceptionHandler(ViaCepUnavailableException.class)
    ProblemDetail viaCepUnavailable(ViaCepUnavailableException e) {
        return problem(HttpStatus.BAD_GATEWAY, "ViaCEP unavailable", e.getMessage());
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}

package com.sladamos.trips.api;

import com.sladamos.trips.domain.exception.InvalidTripsValueException;
import com.sladamos.trips.domain.exception.TripsConflictException;
import com.sladamos.trips.domain.exception.TripsNotFoundException;
import com.sladamos.trips.domain.exception.TripsRuleViolationException;
import com.sladamos.trips.domain.exception.TripsUnavailableException;
import java.sql.SQLException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(basePackageClasses = TripsApiExceptionHandler.class)
public class TripsApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(TripsApiExceptionHandler.class);

    private static final String MESSAGE_KEY = "messageKey";

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ProblemDetail tripsNotFound(TripsNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ProblemDetail invalidTripsValue(InvalidTripsValueException exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public ProblemDetail tripsRuleViolation(TripsRuleViolationException exception) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.CONFLICT)
    public ProblemDetail tripsConflict(TripsConflictException exception) {
        return problem(HttpStatus.CONFLICT, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ProblemDetail tripsUnavailable(TripsUnavailableException exception) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, exception.messageKey());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ProblemDetail unreadableTripsRequest() {
        return problem(HttpStatus.BAD_REQUEST, "trips.validation.request");
    }

    /** Also when a transaction could not start, as Spring looks for a handler of the cause then. */
    @ExceptionHandler({SQLException.class, DataAccessResourceFailureException.class})
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ProblemDetail tripsDatabaseUnavailable(Exception exception) {
        log.error("The database with trips does not answer", exception);
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "trips.offline");
    }

    private ProblemDetail problem(HttpStatus status, String messageKey) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, messageKey);
        problem.setProperty(MESSAGE_KEY, messageKey);
        return problem;
    }
}

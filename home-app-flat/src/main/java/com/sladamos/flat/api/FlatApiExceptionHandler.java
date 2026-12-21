package com.sladamos.flat.api;

import com.sladamos.flat.domain.exception.FlatNotFoundException;
import com.sladamos.flat.domain.exception.FlatRuleViolationException;
import com.sladamos.flat.domain.exception.InvalidFlatValueException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(basePackageClasses = FlatApiExceptionHandler.class)
public class FlatApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(FlatApiExceptionHandler.class);

    private static final String MESSAGE_KEY = "messageKey";

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ProblemDetail flatNotFound(FlatNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ProblemDetail invalidFlatValue(InvalidFlatValueException exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public ProblemDetail flatRuleViolation(FlatRuleViolationException exception) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, exception.messageKey());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ProblemDetail unreadableFlatRequest() {
        return problem(HttpStatus.BAD_REQUEST, "flat.validation.request");
    }

    @ExceptionHandler({CannotCreateTransactionException.class, DataAccessResourceFailureException.class})
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ProblemDetail flatDatabaseUnavailable(Exception exception) {
        log.error("The database with flats does not answer", exception);
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "flat.error.database");
    }

    private ProblemDetail problem(HttpStatus status, String messageKey) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, messageKey);
        problem.setProperty(MESSAGE_KEY, messageKey);
        return problem;
    }
}

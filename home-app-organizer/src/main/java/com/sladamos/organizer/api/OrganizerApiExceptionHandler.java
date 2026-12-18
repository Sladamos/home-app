package com.sladamos.organizer.api;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.exception.OrganizerNotFoundException;
import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import com.sladamos.organizer.domain.exception.OrganizerStorageException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackageClasses = OrganizerApiExceptionHandler.class)
public class OrganizerApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(OrganizerApiExceptionHandler.class);

    private static final String MESSAGE_KEY = "messageKey";

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ProblemDetail organizerNotFound(OrganizerNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ProblemDetail invalidOrganizerValue(InvalidOrganizerValueException exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public ProblemDetail organizerRuleViolation(OrganizerRuleViolationException exception) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ProblemDetail organizerStorageUnavailable(OrganizerStorageException exception) {
        log.error("The files of the organizer are not available", exception);
        return problem(HttpStatus.SERVICE_UNAVAILABLE, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ProblemDetail unreadableOrganizerRequest(HttpMessageNotReadableException exception) {
        return problem(HttpStatus.BAD_REQUEST, "organizer.validation.request");
    }

    private ProblemDetail problem(HttpStatus status, String messageKey) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, messageKey);
        problem.setProperty(MESSAGE_KEY, messageKey);
        return problem;
    }
}

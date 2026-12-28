package com.sladamos.sport.api;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackageClasses = SportApiExceptionHandler.class)
public class SportApiExceptionHandler {

    private static final String MESSAGE_KEY = "messageKey";

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ProblemDetail sportNotFound(SportNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ProblemDetail invalidSportValue(InvalidSportValueException exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public ProblemDetail sportRuleViolation(SportRuleViolationException exception) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ProblemDetail sportServiceUnavailable(SportServiceUnavailableException exception) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ProblemDetail unreadableSportRequest(HttpMessageNotReadableException exception) {
        return problem(HttpStatus.BAD_REQUEST, "sport.validation.request");
    }

    private ProblemDetail problem(HttpStatus status, String messageKey) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, messageKey);
        problem.setProperty(MESSAGE_KEY, messageKey);
        return problem;
    }
}

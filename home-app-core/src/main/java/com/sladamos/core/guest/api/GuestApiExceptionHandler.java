package com.sladamos.core.guest.api;

import com.sladamos.core.guest.application.GuestNotFoundException;
import com.sladamos.core.guest.application.GuestRuleViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackageClasses = GuestApiExceptionHandler.class)
public class GuestApiExceptionHandler {

    private static final String MESSAGE_KEY = "messageKey";

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ProblemDetail guestNotFound(GuestNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "guests.notFound");
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.CONFLICT)
    public ProblemDetail guestRuleViolation(GuestRuleViolationException exception) {
        return problem(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ProblemDetail unreadableGuestRequest(HttpMessageNotReadableException exception) {
        return problem(HttpStatus.BAD_REQUEST, "guests.request");
    }

    private ProblemDetail problem(HttpStatus status, String messageKey) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, messageKey);
        problem.setProperty(MESSAGE_KEY, messageKey);
        return problem;
    }
}

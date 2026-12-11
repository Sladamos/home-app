package com.sladamos.finance.api;

import com.sladamos.finance.domain.exception.FinanceNotFoundException;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackageClasses = FinanceApiExceptionHandler.class)
public class FinanceApiExceptionHandler {

    private static final String MESSAGE_KEY = "messageKey";

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ProblemDetail financeNotFound(FinanceNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ProblemDetail invalidFinanceValue(InvalidFinanceValueException exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public ProblemDetail financeRuleViolation(FinanceRuleViolationException exception) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, exception.messageKey());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ProblemDetail unreadableFinanceRequest(HttpMessageNotReadableException exception) {
        return problem(HttpStatus.BAD_REQUEST, "finance.validation.request");
    }

    private ProblemDetail problem(HttpStatus status, String messageKey) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, messageKey);
        problem.setProperty(MESSAGE_KEY, messageKey);
        return problem;
    }
}
